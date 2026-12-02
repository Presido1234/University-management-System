package uni;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/** Allows a user to change their own password. */
public final class ChangePasswordDialog {

    private ChangePasswordDialog() {
    }

    public static void show(Component parent) {
        String sessionUser = Session.username;
        JDialog dialog = new JDialog(
                parent == null ? null : SwingUtilities.getWindowAncestor(parent),
                "Change Password", Dialog.ModalityType.APPLICATION_MODAL);

        JTextField username = new JTextField(sessionUser == null ? "" : sessionUser);
        JPasswordField current = new JPasswordField();
        JPasswordField next = new JPasswordField();
        JPasswordField confirm = new JPasswordField();

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        form.add(new JLabel("Username:"));
        form.add(username);
        form.add(new JLabel("Current Password:"));
        form.add(current);
        form.add(new JLabel("New Password:"));
        form.add(next);
        form.add(new JLabel("Confirm New Password:"));
        form.add(confirm);

        JButton save = new JButton("Change Password");
        JButton cancel = new JButton("Cancel");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(save);

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);

        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            String user = username.getText().trim();
            String oldPass = new String(current.getPassword());
            String newPass = new String(next.getPassword());
            String confirmPass = new String(confirm.getPassword());

            if (user.isEmpty() || oldPass.isEmpty() || newPass.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "All fields are required.");
                return;
            }
            if (newPass.length() < 4) {
                JOptionPane.showMessageDialog(dialog, "The new password must be at least 4 characters.");
                return;
            }
            if (!newPass.equals(confirmPass)) {
                JOptionPane.showMessageDialog(dialog, "The new passwords do not match.");
                return;
            }
            if (sessionUser != null && !sessionUser.equalsIgnoreCase(user)) {
                JOptionPane.showMessageDialog(dialog, "You can only change your own password.");
                return;
            }
            if (update(user, oldPass, newPass)) {
                Audit.log("PASSWORD_CHANGE", "login", user, "Password changed");
                JOptionPane.showMessageDialog(dialog, "Your password has been changed.");
                dialog.dispose();
            } else {
                JOptionPane.showMessageDialog(dialog, "The username or current password is incorrect.");
            }
        });

        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    private static boolean update(String username, String oldPass, String newPass) {
        String select = "SELECT password FROM login WHERE username=? OR email=?";
        try (Connection conn = DBConnection.getConnection()) {
            String stored;
            try (PreparedStatement ps = conn.prepareStatement(select)) {
                ps.setString(1, username);
                ps.setString(2, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return false;
                    }
                    stored = rs.getString("password");
                }
            }
            if (!PasswordUtil.verify(oldPass, stored)) {
                return false;
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE login SET password=? WHERE username=?")) {
                ps.setString(1, PasswordUtil.hash(newPass));
                ps.setString(2, username);
                ps.executeUpdate();
            }
            return true;
        } catch (Exception e) {
            System.err.println("Password change failed: " + e.getMessage());
            return false;
        }
    }
}
