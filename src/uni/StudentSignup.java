package uni;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Calendar;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

public class StudentSignup extends JFrame {

    private final JTextField nameField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField dobField = new JTextField();
    private final JComboBox<Departments.Item> deptField = Departments.comboBox();
    private final JComboBox<String> levelField = UiFactory.levelCombo("100");
    private final JPasswordField passwordField = new JPasswordField();
    private final JPasswordField confirmField = new JPasswordField();

    public StudentSignup() {
        setTitle("Student Account Registration");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.setBackground(UiTheme.CARD);
        form.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        form.add(new JLabel("Full Name:"));
        form.add(nameField);
        form.add(new JLabel("Email Address:"));
        form.add(emailField);
        form.add(new JLabel("Date of Birth:"));
        form.add(dobField);
        form.add(new JLabel("Department:"));
        form.add(deptField);
        form.add(new JLabel("Level:"));
        form.add(levelField);
        form.add(new JLabel("Password:"));
        form.add(passwordField);
        form.add(new JLabel("Confirm Password:"));
        form.add(confirmField);

        JButton createButton = new JButton("Create Account");
        JButton backButton = new JButton("Back to Login");
        UiTheme.styleButton(createButton, true);
        UiTheme.styleButton(backButton, false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        buttons.setBackground(UiTheme.BACKGROUND);
        buttons.add(backButton);
        buttons.add(createButton);

        JLabel heading = new JLabel("STUDENT ACCOUNT REGISTRATION", SwingConstants.CENTER);
        heading.setFont(UiTheme.font(Font.BOLD, 20f));
        heading.setForeground(UiTheme.ACCENT_DARK);
        heading.setBorder(BorderFactory.createEmptyBorder(22, 16, 8, 16));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTheme.BACKGROUND);
        header.add(heading, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        getContentPane().setBackground(UiTheme.BACKGROUND);
        add(header, BorderLayout.NORTH);
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        createButton.addActionListener(e -> createAccount());
        backButton.addActionListener(e -> {
            new loginpage().setVisible(true);
            dispose();
        });

        pack();
        setMinimumSize(new Dimension(540, 560));
        setSize(560, Math.max(580, getHeight()));
        setLocationRelativeTo(null);
        UiTheme.apply(this);
        revalidate();
    }

    private void createAccount() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String dob = dobField.getText().trim();
        Departments.Item dept = Departments.selected(deptField);
        String password = new String(passwordField.getPassword());
        String confirm = new String(confirmField.getPassword());

        if (name.isEmpty() || email.isEmpty() || dob.isEmpty() || dept == null || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all fields.");
            return;
        }
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            JOptionPane.showMessageDialog(this, "Please enter a valid email address.");
            return;
        }
        if (!password.equals(confirm)) {
            JOptionPane.showMessageDialog(this, "Passwords do not match.");
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String matric = generateMatric(conn);
                int level = Integer.parseInt(String.valueOf(levelField.getSelectedItem()));

                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO stureg (sid, sname, dob, dept, email, level, cgpa, dept_code) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                    ps.setString(1, matric);
                    ps.setString(2, name);
                    ps.setString(3, dob);
                    ps.setString(4, dept.name);
                    ps.setString(5, email);
                    ps.setInt(6, level);
                    ps.setDouble(7, 0.00);
                    ps.setString(8, dept.code);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO login (username, password, email, role, linked_id, dept_code) "
                        + "VALUES (?, ?, ?, ?, ?, ?)")) {
                    ps.setString(1, matric);
                    ps.setString(2, PasswordUtil.hash(password));
                    ps.setString(3, email);
                    ps.setString(4, "student");
                    ps.setString(5, matric);
                    ps.setString(6, dept.code);
                    ps.executeUpdate();
                }

                conn.commit();
                Audit.log("STUDENT_SIGNUP", "student", matric, name + " (" + email + ")");

                JOptionPane.showMessageDialog(this,
                        "Account created successfully!\n\nYour matric number is: " + matric
                        + "\nLog in with either your matric number or email address.");
                nameField.setText("");
                emailField.setText("");
                dobField.setText("");
                deptField.setSelectedIndex(0);
                levelField.setSelectedItem("100");
                passwordField.setText("");
                confirmField.setText("");
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Registration failed: " + ex.getMessage());
        }
    }

    private String generateMatric(Connection conn) throws SQLException {
        String year = String.valueOf(Calendar.getInstance().get(Calendar.YEAR));
        String prefix = "MAT" + year;

        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(sid, ?) AS UNSIGNED)), 0) "
                + "FROM stureg WHERE sid LIKE ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, prefix.length() + 1);
            ps.setString(2, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                int next = rs.next() ? rs.getInt(1) + 1 : 1;
                return prefix + String.format("%04d", next);
            }
        }
    }
}
