package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class DepartmentPanel extends ModulePanel {

    public DepartmentPanel() {
        super("Departments", "Browse university departments. Administrators manage codes, names, faculty and capacity.",
                new String[]{"Dept Code", "Dept Name", "Faculty", "Capacity"}, "departments");
        if (admin) {
            action("Add Department", false, e -> addDepartment());
            action("Edit", false, e -> editDepartment());
            action("Delete", true, e -> deleteDepartment());
        }
        refresh();
    }

    @Override
    protected void load() {
        String sql = "SELECT d.dcode, d.dname, COALESCE(f.fname, d.faculty_code) AS faculty, d.capacity "
                + "FROM department d LEFT JOIN faculty f ON f.fcode = d.faculty_code ORDER BY d.dcode";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{rs.getString("dcode"), rs.getString("dname"),
                    rs.getString("faculty"), rs.getString("capacity")});
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load departments: " + e.getMessage());
        }
    }

    private void addDepartment() {
        JTextField code = UiFactory.textField();
        JTextField name = UiFactory.textField();
        JComboBox<Faculties.Item> faculty = Faculties.comboBox();
        JTextField capacity = UiFactory.textField();
        Values values = showForm("Add Department", code, name, faculty, capacity);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO department (dcode, dname, capacity, faculty_code) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, values.code);
            ps.setString(2, values.name);
            ps.setString(3, values.capacity);
            ps.setString(4, values.facultyCode);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not add department: " + e.getMessage());
        }
    }

    private void editDepartment() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String originalCode = String.valueOf(model.getValueAt(row, 0));
        JTextField code = UiFactory.textField();
        JTextField name = UiFactory.textField();
        JComboBox<Faculties.Item> faculty = Faculties.comboBox();
        JTextField capacity = UiFactory.textField();
        code.setText(originalCode);
        name.setText(String.valueOf(model.getValueAt(row, 1)));
        Faculties.select(faculty, facultyCodeOf(originalCode));
        capacity.setText(String.valueOf(model.getValueAt(row, 3)));

        Values values = showForm("Edit Department", code, name, faculty, capacity);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE department SET dcode=?, dname=?, capacity=?, faculty_code=? WHERE dcode=?")) {
            ps.setString(1, values.code);
            ps.setString(2, values.name);
            ps.setString(3, values.capacity);
            ps.setString(4, values.facultyCode);
            ps.setString(5, originalCode);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update department: " + e.getMessage());
        }
    }

    private String facultyCodeOf(String dcode) {
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("SELECT faculty_code FROM department WHERE dcode=?")) {
            ps.setString(1, dcode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        } catch (SQLException ignored) {
        }
        return null;
    }

    private void deleteDepartment() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String code = String.valueOf(model.getValueAt(row, 0));
        if (JOptionPane.showConfirmDialog(this, "Delete department " + code + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("DELETE FROM department WHERE dcode=?")) {
            ps.setString(1, code);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not delete department: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a department first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private Values showForm(String title, JTextField code, JTextField name,
            JComboBox<Faculties.Item> faculty, JTextField capacity) {
        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "Dept Code", code);
        UiFactory.addFormRow(form, "Dept Name", name);
        UiFactory.addFormRow(form, "Faculty", faculty);
        UiFactory.addFormRow(form, "Capacity", capacity);

        if (JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return null;
        }
        if (code.getText().trim().isEmpty() || name.getText().trim().isEmpty()
                || capacity.getText().trim().isEmpty()) {
            UiFactory.info(this, "All fields are required.");
            return null;
        }
        Faculties.Item facultyItem = Faculties.selected(faculty);
        if (facultyItem == null) {
            UiFactory.info(this, "Select a faculty.");
            return null;
        }
        return new Values(code.getText().trim(), name.getText().trim(),
                capacity.getText().trim(), facultyItem.code);
    }

    private static final class Values {

        final String code;
        final String name;
        final String capacity;
        final String facultyCode;

        Values(String code, String name, String capacity, String facultyCode) {
            this.code = code;
            this.name = name;
            this.capacity = capacity;
            this.facultyCode = facultyCode;
        }
    }
}
