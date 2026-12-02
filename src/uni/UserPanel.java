package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Administrator view for managing login accounts and roles (requirement F1). */
public class UserPanel extends ModulePanel {

    private static final String[] COLUMNS = {"Username", "Email", "Role", "Linked ID", "Department"};
    private static final String[] ROLES = {"student", "lecturer", "hod", "bursar", "admin"};

    public UserPanel() {
        super("User & Access", "Create accounts and assign each user a role.", COLUMNS, "users");
        if (Session.isAdmin()) {
            action("Add User", false, e -> addUser());
            action("Edit", false, e -> editUser());
            action("Reset Password", false, e -> resetPassword());
            action("Delete", true, e -> deleteUser());
        }
        refresh();
    }

    @Override
    protected void load() {
        String sql = "SELECT username, email, role, linked_id, dept_code FROM login ORDER BY role, username";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{rs.getString("username"), rs.getString("email"),
                    rs.getString("role"), nullToDash(rs.getString("linked_id")),
                    nullToDash(rs.getString("dept_code"))});
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load users: " + e.getMessage());
        }
    }

    private void addUser() {
        JTextField username = UiFactory.textField();
        JTextField email = UiFactory.textField();
        JComboBox<String> role = new JComboBox<>(ROLES);
        JTextField linked = UiFactory.textField();
        JTextField dept = UiFactory.textField();
        JPasswordField password = new JPasswordField();

        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "Username", username);
        UiFactory.addFormRow(form, "Email", email);
        UiFactory.addFormRow(form, "Role", role);
        UiFactory.addFormRow(form, "Linked Staff/Student ID", linked);
        UiFactory.addFormRow(form, "Department Code", dept);
        UiFactory.addFormRow(form, "Password", password);

        if (JOptionPane.showConfirmDialog(this, form, "Add User",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        String user = username.getText().trim();
        String pass = new String(password.getPassword());
        if (user.isEmpty() || pass.isEmpty()) {
            UiFactory.info(this, "Username and password are required.");
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO login (username, password, email, role, linked_id, dept_code) "
                        + "VALUES (?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, user);
            ps.setString(2, PasswordUtil.hash(pass));
            ps.setString(3, emptyToNull(email.getText().trim()));
            ps.setString(4, String.valueOf(role.getSelectedItem()));
            ps.setString(5, emptyToNull(linked.getText().trim()));
            ps.setString(6, emptyToNull(dept.getText().trim()));
            ps.executeUpdate();
            Audit.log("USER_CREATE", "login", user, "Role " + role.getSelectedItem());
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not add user: " + e.getMessage());
        }
    }

    private void editUser() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String original = String.valueOf(model.getValueAt(row, 0));
        JTextField username = UiFactory.textField();
        JTextField email = UiFactory.textField();
        JComboBox<String> role = new JComboBox<>(ROLES);
        JTextField linked = UiFactory.textField();
        JTextField dept = UiFactory.textField();
        username.setText(original);
        email.setText(dashToEmpty(String.valueOf(model.getValueAt(row, 1))));
        role.setSelectedItem(String.valueOf(model.getValueAt(row, 2)));
        linked.setText(dashToEmpty(String.valueOf(model.getValueAt(row, 3))));
        dept.setText(dashToEmpty(String.valueOf(model.getValueAt(row, 4))));

        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "Username", username);
        UiFactory.addFormRow(form, "Email", email);
        UiFactory.addFormRow(form, "Role", role);
        UiFactory.addFormRow(form, "Linked Staff/Student ID", linked);
        UiFactory.addFormRow(form, "Department Code", dept);

        if (JOptionPane.showConfirmDialog(this, form, "Edit User",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE login SET username=?, email=?, role=?, linked_id=?, dept_code=? WHERE username=?")) {
            ps.setString(1, username.getText().trim());
            ps.setString(2, emptyToNull(email.getText().trim()));
            ps.setString(3, String.valueOf(role.getSelectedItem()));
            ps.setString(4, emptyToNull(linked.getText().trim()));
            ps.setString(5, emptyToNull(dept.getText().trim()));
            ps.setString(6, original);
            ps.executeUpdate();
            Audit.log("USER_UPDATE", "login", original, "Role " + role.getSelectedItem());
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update user: " + e.getMessage());
        }
    }

    private void resetPassword() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String username = String.valueOf(model.getValueAt(row, 0));
        JPasswordField password = new JPasswordField();
        if (JOptionPane.showConfirmDialog(this, password, "New password for " + username,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        String pass = new String(password.getPassword());
        if (pass.length() < 4) {
            UiFactory.info(this, "The password must be at least 4 characters.");
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE login SET password=? WHERE username=?")) {
            ps.setString(1, PasswordUtil.hash(pass));
            ps.setString(2, username);
            ps.executeUpdate();
            Audit.log("PASSWORD_RESET", "login", username, "Password reset by administrator");
            UiFactory.info(this, "Password reset for " + username + ".");
        } catch (SQLException e) {
            UiFactory.error(this, "Could not reset password: " + e.getMessage());
        }
    }

    private void deleteUser() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String username = String.valueOf(model.getValueAt(row, 0));
        if ("admin".equalsIgnoreCase(username)) {
            UiFactory.info(this, "The primary administrator account cannot be deleted.");
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Delete user " + username + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("DELETE FROM login WHERE username=?")) {
            ps.setString(1, username);
            ps.executeUpdate();
            Audit.log("USER_DELETE", "login", username, "Deleted");
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not delete user: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a user first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private static String nullToDash(String value) {
        return value == null || value.trim().isEmpty() ? "-" : value;
    }

    private static String dashToEmpty(String value) {
        return "-".equals(value) ? "" : value;
    }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}
