package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class FacultyPanel extends ModulePanel {

    public FacultyPanel() {
        super("Faculties", "Browse university faculties. Administrators manage codes and names.",
                new String[]{"Faculty Code", "Faculty Name", "Departments", "Programmes"}, "faculties");
        if (admin) {
            action("Add Faculty", false, e -> addFaculty());
            action("Edit", false, e -> editFaculty());
            action("Delete", true, e -> deleteFaculty());
        }
        refresh();
    }

    @Override
    protected void load() {
        String sql = "SELECT f.fcode, f.fname, "
                + "(SELECT COUNT(*) FROM department d WHERE d.faculty_code = f.fcode) AS dept_count, "
                + "(SELECT COUNT(*) FROM programme p WHERE p.fcode = f.fcode) AS prog_count "
                + "FROM faculty f ORDER BY f.fcode";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{rs.getString("fcode"), rs.getString("fname"),
                    rs.getInt("dept_count"), rs.getInt("prog_count")});
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load faculties: " + e.getMessage());
        }
    }

    private void addFaculty() {
        JTextField code = UiFactory.textField();
        JTextField name = UiFactory.textField();
        Values values = showForm("Add Faculty", code, name);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO faculty (fcode, fname) VALUES (?, ?)")) {
            ps.setString(1, values.code);
            ps.setString(2, values.name);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not add faculty: " + e.getMessage());
        }
    }

    private void editFaculty() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String originalCode = String.valueOf(model.getValueAt(row, 0));
        JTextField code = UiFactory.textField();
        JTextField name = UiFactory.textField();
        code.setText(originalCode);
        name.setText(String.valueOf(model.getValueAt(row, 1)));

        Values values = showForm("Edit Faculty", code, name);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE faculty SET fcode=?, fname=? WHERE fcode=?")) {
                ps.setString(1, values.code);
                ps.setString(2, values.name);
                ps.setString(3, originalCode);
                ps.executeUpdate();
            }
            if (!originalCode.equalsIgnoreCase(values.code)) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE department SET faculty_code=? WHERE faculty_code=?")) {
                    ps.setString(1, values.code);
                    ps.setString(2, originalCode);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE programme SET fcode=? WHERE fcode=?")) {
                    ps.setString(1, values.code);
                    ps.setString(2, originalCode);
                    ps.executeUpdate();
                }
            }
            conn.commit();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update faculty: " + e.getMessage());
        }
    }

    private void deleteFaculty() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String code = String.valueOf(model.getValueAt(row, 0));
        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT (SELECT COUNT(*) FROM department WHERE faculty_code=?) "
                    + "+ (SELECT COUNT(*) FROM programme WHERE fcode=?)")) {
                ps.setString(1, code);
                ps.setString(2, code);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        UiFactory.info(this, "Move or delete the departments and programmes "
                                + "under this faculty before deleting it.");
                        return;
                    }
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not check faculty usage: " + e.getMessage());
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Delete faculty " + code + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("DELETE FROM faculty WHERE fcode=?")) {
            ps.setString(1, code);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not delete faculty: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a faculty first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private Values showForm(String title, JTextField code, JTextField name) {
        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "Faculty Code", code);
        UiFactory.addFormRow(form, "Faculty Name", name);

        if (JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return null;
        }
        if (code.getText().trim().isEmpty() || name.getText().trim().isEmpty()) {
            UiFactory.info(this, "All fields are required.");
            return null;
        }
        return new Values(code.getText().trim(), name.getText().trim());
    }

    private static final class Values {

        final String code;
        final String name;

        Values(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }
}
