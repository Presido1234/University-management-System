package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class StudentRegistrationPanel extends ModulePanel {

    private static final String[] COLUMNS = {"SID", "Student Name", "Level", "CGPA", "DOB",
        "Department", "Email", "Status"};
    private static final String[] STATUSES = {"active", "suspended", "graduated"};

    public StudentRegistrationPanel() {
        super("Student Registration",
                "Register students with their level, department, status and CGPA.",
                COLUMNS, "students");
        if (admin) {
            action("Add Student", false, e -> addStudent());
            action("Import CSV", false, e -> CsvImporter.importStudents(this));
            action("Edit", false, e -> editStudent());
            action("Delete", true, e -> deleteStudent());
        }
        refresh();
    }

    @Override
    protected void load() {
        String sql = "SELECT sid, sname, level, cgpa, dob, dept, email, status "
                + "FROM stureg ORDER BY level, sid";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{rs.getString("sid"), rs.getString("sname"),
                    rs.getInt("level"), formatCgpa(rs.getDouble("cgpa")),
                    rs.getString("dob"), rs.getString("dept"), rs.getString("email"),
                    rs.getString("status")});
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load students: " + e.getMessage());
        }
    }

    private static String formatCgpa(double cgpa) {
        return String.format(java.util.Locale.US, "%.2f", cgpa);
    }

    private void addStudent() {
        JTextField sid = UiFactory.textField();
        JTextField sname = UiFactory.textField();
        JComboBox<String> level = UiFactory.levelCombo("100");
        JTextField cgpa = UiFactory.textField();
        cgpa.setText("0.00");
        JTextField dob = UiFactory.textField();
        JComboBox<Departments.Item> dept = Departments.comboBox();
        JTextField email = UiFactory.textField();
        JComboBox<String> status = new JComboBox<>(STATUSES);
        Values values = showForm("Add Student", sid, sname, level, cgpa, dob, dept, email, status);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO stureg (sid, sname, dob, dept, email, level, cgpa, dept_code, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, values.sid);
            ps.setString(2, values.sname);
            ps.setString(3, values.dob);
            ps.setString(4, values.deptName);
            ps.setString(5, values.email);
            ps.setInt(6, values.level);
            ps.setDouble(7, values.cgpa);
            ps.setString(8, values.deptCode);
            ps.setString(9, values.status);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not add student: " + e.getMessage());
        }
    }

    private void editStudent() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String originalSid = String.valueOf(model.getValueAt(row, 0));
        JTextField sid = UiFactory.textField();
        JTextField sname = UiFactory.textField();
        JComboBox<String> level = UiFactory.levelCombo(String.valueOf(model.getValueAt(row, 2)));
        JTextField cgpa = UiFactory.textField();
        JTextField dob = UiFactory.textField();
        JComboBox<Departments.Item> dept = Departments.comboBox();
        Departments.select(dept, deptCodeOf(originalSid));
        JTextField email = UiFactory.textField();
        JComboBox<String> status = new JComboBox<>(STATUSES);
        sid.setText(originalSid);
        sname.setText(String.valueOf(model.getValueAt(row, 1)));
        cgpa.setText(String.valueOf(model.getValueAt(row, 3)));
        dob.setText(String.valueOf(model.getValueAt(row, 4)));
        Object emailValue = model.getValueAt(row, 6);
        email.setText(emailValue == null ? "" : emailValue.toString());
        status.setSelectedItem(String.valueOf(model.getValueAt(row, 7)));

        Values values = showForm("Edit Student", sid, sname, level, cgpa, dob, dept, email, status);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE stureg SET sid=?, sname=?, dob=?, dept=?, email=?, level=?, cgpa=?, "
                        + "dept_code=?, status=? WHERE sid=?")) {
            ps.setString(1, values.sid);
            ps.setString(2, values.sname);
            ps.setString(3, values.dob);
            ps.setString(4, values.deptName);
            ps.setString(5, values.email);
            ps.setInt(6, values.level);
            ps.setDouble(7, values.cgpa);
            ps.setString(8, values.deptCode);
            ps.setString(9, values.status);
            ps.setString(10, originalSid);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update student: " + e.getMessage());
        }
    }

    private String deptCodeOf(String sid) {
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("SELECT dept_code FROM stureg WHERE sid=?")) {
            ps.setString(1, sid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        } catch (SQLException ignored) {
        }
        return null;
    }

    private void deleteStudent() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String sid = String.valueOf(model.getValueAt(row, 0));
        if (JOptionPane.showConfirmDialog(this, "Delete student " + sid + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("DELETE FROM stureg WHERE sid=?")) {
            ps.setString(1, sid);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not delete student: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a student first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private Values showForm(String title, JTextField sid, JTextField sname, JComboBox<String> level,
            JTextField cgpa, JTextField dob, JComboBox<Departments.Item> dept, JTextField email,
            JComboBox<String> status) {
        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "SID / Matric", sid);
        UiFactory.addFormRow(form, "Student Name", sname);
        UiFactory.addFormRow(form, "Level", level);
        UiFactory.addFormRow(form, "CGPA (0.00 - 5.00)", cgpa);
        UiFactory.addFormRow(form, "Date of Birth", dob);
        UiFactory.addFormRow(form, "Department", dept);
        UiFactory.addFormRow(form, "Email", email);
        UiFactory.addFormRow(form, "Status", status);

        if (JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return null;
        }
        if (sid.getText().trim().isEmpty() || sname.getText().trim().isEmpty()
                || dob.getText().trim().isEmpty()) {
            UiFactory.info(this, "SID, name and DOB are required.");
            return null;
        }
        Departments.Item deptItem = Departments.selected(dept);
        if (deptItem == null) {
            UiFactory.info(this, "Select a department.");
            return null;
        }
        int levelValue;
        double cgpaValue;
        try {
            levelValue = Integer.parseInt(String.valueOf(level.getSelectedItem()));
            cgpaValue = Double.parseDouble(cgpa.getText().trim());
            if (cgpaValue < 0.0 || cgpaValue > 5.0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            UiFactory.info(this, "Enter a CGPA between 0.00 and 5.00.");
            return null;
        }
        return new Values(sid.getText().trim(), sname.getText().trim(), dob.getText().trim(),
                deptItem.name, email.getText().trim(), levelValue, cgpaValue, deptItem.code,
                String.valueOf(status.getSelectedItem()));
    }

    private static final class Values {

        final String sid;
        final String sname;
        final String dob;
        final String deptName;
        final String email;
        final int level;
        final double cgpa;
        final String deptCode;
        final String status;

        Values(String sid, String sname, String dob, String deptName, String email, int level,
                double cgpa, String deptCode, String status) {
            this.sid = sid;
            this.sname = sname;
            this.dob = dob;
            this.deptName = deptName;
            this.email = email;
            this.level = level;
            this.cgpa = cgpa;
            this.deptCode = deptCode;
            this.status = status;
        }
    }
}
