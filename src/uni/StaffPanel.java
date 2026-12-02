package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class StaffPanel extends ModulePanel {

    private static final String[] COLUMNS = {"TID", "TName", "Qualification", "Date of Joining", "Department"};

    public StaffPanel() {
        super("Staff", "Staff directory. Administrators can register, edit and remove staff members.",
                COLUMNS, "staff");
        if (admin) {
            action("Add Staff", false, e -> addStaff());
            action("Edit", false, e -> editStaff());
            action("Delete", true, e -> deleteStaff());
        }
        refresh();
    }

    @Override
    protected void load() {
        String sql = "SELECT tid, tname, qualification, dateofjoining, department FROM staff ORDER BY tid";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{rs.getString("tid"), rs.getString("tname"),
                    rs.getString("qualification"), rs.getString("dateofjoining"), rs.getString("department")});
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load staff: " + e.getMessage());
        }
    }

    private void addStaff() {
        JTextField tid = UiFactory.textField();
        JTextField tname = UiFactory.textField();
        JTextField qualification = UiFactory.textField();
        JTextField joining = UiFactory.textField();
        JTextField department = UiFactory.textField();
        Values values = showForm("Add Staff", tid, tname, qualification, joining, department);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO staff (tid, tname, qualification, dateofjoining, department) "
                        + "VALUES (?, ?, ?, ?, ?)")) {
            ps.setString(1, values.tid);
            ps.setString(2, values.tname);
            ps.setString(3, values.qualification);
            ps.setString(4, values.joining);
            ps.setString(5, values.department);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not add staff: " + e.getMessage());
        }
    }

    private void editStaff() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String originalTid = String.valueOf(model.getValueAt(row, 0));
        JTextField tid = UiFactory.textField();
        JTextField tname = UiFactory.textField();
        JTextField qualification = UiFactory.textField();
        JTextField joining = UiFactory.textField();
        JTextField department = UiFactory.textField();
        tid.setText(originalTid);
        tname.setText(String.valueOf(model.getValueAt(row, 1)));
        qualification.setText(String.valueOf(model.getValueAt(row, 2)));
        joining.setText(String.valueOf(model.getValueAt(row, 3)));
        department.setText(String.valueOf(model.getValueAt(row, 4)));

        Values values = showForm("Edit Staff", tid, tname, qualification, joining, department);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE staff SET tid=?, tname=?, qualification=?, dateofjoining=?, department=? "
                        + "WHERE tid=?")) {
            ps.setString(1, values.tid);
            ps.setString(2, values.tname);
            ps.setString(3, values.qualification);
            ps.setString(4, values.joining);
            ps.setString(5, values.department);
            ps.setString(6, originalTid);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update staff: " + e.getMessage());
        }
    }

    private void deleteStaff() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String tid = String.valueOf(model.getValueAt(row, 0));
        if (JOptionPane.showConfirmDialog(this, "Delete staff " + tid + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("DELETE FROM staff WHERE tid=?")) {
            ps.setString(1, tid);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not delete staff: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a staff member first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private Values showForm(String title, JTextField tid, JTextField tname, JTextField qualification,
            JTextField joining, JTextField department) {
        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "TID", tid);
        UiFactory.addFormRow(form, "TName", tname);
        UiFactory.addFormRow(form, "Qualification", qualification);
        UiFactory.addFormRow(form, "Date of Joining", joining);
        UiFactory.addFormRow(form, "Department", department);

        if (JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return null;
        }
        if (tid.getText().trim().isEmpty() || tname.getText().trim().isEmpty()
                || qualification.getText().trim().isEmpty() || joining.getText().trim().isEmpty()
                || department.getText().trim().isEmpty()) {
            UiFactory.info(this, "All fields are required.");
            return null;
        }
        return new Values(tid.getText().trim(), tname.getText().trim(), qualification.getText().trim(),
                joining.getText().trim(), department.getText().trim());
    }

    private static final class Values {

        final String tid;
        final String tname;
        final String qualification;
        final String joining;
        final String department;

        Values(String tid, String tname, String qualification, String joining, String department) {
            this.tid = tid;
            this.tname = tname;
            this.qualification = qualification;
            this.joining = joining;
            this.department = department;
        }
    }
}
