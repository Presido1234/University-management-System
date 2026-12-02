package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class ProgrammePanel extends ModulePanel {

    public ProgrammePanel() {
        super("Programmes", "Browse degree programmes and their faculty, department and duration.",
                new String[]{"Programme Code", "Programme Name", "Faculty", "Department", "Duration"}, "programmes");
        if (admin) {
            action("Add Programme", false, e -> addProgramme());
            action("Edit", false, e -> editProgramme());
            action("Delete", true, e -> deleteProgramme());
        }
        refresh();
    }

    @Override
    protected void load() {
        String sql = "SELECT p.pcode, p.pname, COALESCE(f.fname, p.fcode) AS faculty, "
                + "COALESCE(d.dname, p.dcode) AS department, p.duration "
                + "FROM programme p "
                + "LEFT JOIN faculty f ON f.fcode = p.fcode "
                + "LEFT JOIN department d ON d.dcode = p.dcode "
                + "ORDER BY p.pcode";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{rs.getString("pcode"), rs.getString("pname"),
                    rs.getString("faculty"), rs.getString("department"),
                    rs.getInt("duration") + " year(s)"});
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load programmes: " + e.getMessage());
        }
    }

    private void addProgramme() {
        Values values = showForm("Add Programme", null);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO programme (pcode, pname, fcode, dcode, duration) VALUES (?, ?, ?, ?, ?)")) {
            ps.setString(1, values.code);
            ps.setString(2, values.name);
            ps.setString(3, values.facultyCode);
            ps.setString(4, values.deptCode);
            ps.setInt(5, values.duration);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not add programme: " + e.getMessage());
        }
    }

    private void editProgramme() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String originalCode = String.valueOf(model.getValueAt(row, 0));
        String[] current = currentLinks(originalCode);
        Values values = showForm("Edit Programme", new Prefill(originalCode,
                String.valueOf(model.getValueAt(row, 1)), current[0], current[1],
                parseDuration(String.valueOf(model.getValueAt(row, 4)))));
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE programme SET pcode=?, pname=?, fcode=?, dcode=?, duration=? WHERE pcode=?")) {
            ps.setString(1, values.code);
            ps.setString(2, values.name);
            ps.setString(3, values.facultyCode);
            ps.setString(4, values.deptCode);
            ps.setInt(5, values.duration);
            ps.setString(6, originalCode);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update programme: " + e.getMessage());
        }
    }

    private void deleteProgramme() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String code = String.valueOf(model.getValueAt(row, 0));
        if (JOptionPane.showConfirmDialog(this, "Delete programme " + code + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("DELETE FROM programme WHERE pcode=?")) {
            ps.setString(1, code);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not delete programme: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a programme first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private String[] currentLinks(String code) {
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("SELECT fcode, dcode FROM programme WHERE pcode=?")) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new String[]{rs.getString("fcode"), rs.getString("dcode")};
                }
            }
        } catch (SQLException ignored) {
        }
        return new String[]{null, null};
    }

    private static int parseDuration(String text) {
        String digits = text == null ? "" : text.replaceAll("[^0-9]", "");
        try {
            return digits.isEmpty() ? 4 : Integer.parseInt(digits);
        } catch (NumberFormatException ex) {
            return 4;
        }
    }

    private Values showForm(String title, Prefill prefill) {
        JTextField code = UiFactory.textField();
        JTextField name = UiFactory.textField();
        JComboBox<Faculties.Item> faculty = Faculties.comboBox();
        JComboBox<Departments.Item> dept = Departments.comboBox();
        JTextField duration = UiFactory.textField();

        if (prefill != null) {
            code.setText(prefill.code);
            name.setText(prefill.name);
            Faculties.select(faculty, prefill.facultyCode);
            Departments.select(dept, prefill.deptCode);
            duration.setText(String.valueOf(prefill.duration));
        } else {
            duration.setText("4");
        }

        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "Programme Code", code);
        UiFactory.addFormRow(form, "Programme Name", name);
        UiFactory.addFormRow(form, "Faculty", faculty);
        UiFactory.addFormRow(form, "Department", dept);
        UiFactory.addFormRow(form, "Duration (years)", duration);

        if (JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return null;
        }
        if (code.getText().trim().isEmpty() || name.getText().trim().isEmpty()) {
            UiFactory.info(this, "Programme code and name are required.");
            return null;
        }
        Faculties.Item facultyItem = Faculties.selected(faculty);
        Departments.Item deptItem = Departments.selected(dept);
        if (facultyItem == null || deptItem == null) {
            UiFactory.info(this, "Select a faculty and a department.");
            return null;
        }
        int durationValue;
        try {
            durationValue = Integer.parseInt(duration.getText().trim());
            if (durationValue < 1 || durationValue > 10) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            UiFactory.info(this, "Enter a duration between 1 and 10 years.");
            return null;
        }
        return new Values(code.getText().trim(), name.getText().trim(),
                facultyItem.code, deptItem.code, durationValue);
    }

    private static final class Prefill {

        final String code;
        final String name;
        final String facultyCode;
        final String deptCode;
        final int duration;

        Prefill(String code, String name, String facultyCode, String deptCode, int duration) {
            this.code = code;
            this.name = name;
            this.facultyCode = facultyCode;
            this.deptCode = deptCode;
            this.duration = duration;
        }
    }

    private static final class Values {

        final String code;
        final String name;
        final String facultyCode;
        final String deptCode;
        final int duration;

        Values(String code, String name, String facultyCode, String deptCode, int duration) {
            this.code = code;
            this.name = name;
            this.facultyCode = facultyCode;
            this.deptCode = deptCode;
            this.duration = duration;
        }
    }
}
