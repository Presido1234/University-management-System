package uni;

import java.awt.Component;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;

/**
 * Bulk student import from a CSV file (requirement F4).
 *
 * <p>Expected columns: SID, Full Name, DOB, Department Code, Email, Level, Password.
 * The first row may be a header. The password column is optional (defaults to
 * {@code student}) and is stored as a BCrypt hash.</p>
 */
public final class CsvImporter {

    private CsvImporter() {
    }

    public static void importStudents(Component parent) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Import Students from CSV");
        if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        int imported = 0;
        int skipped = 0;
        StringBuilder errors = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));
                Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String line;
                boolean first = true;
                while ((line = reader.readLine()) != null) {
                    if (line.trim().isEmpty()) {
                        continue;
                    }
                    if (first && line.toLowerCase().startsWith("sid")) {
                        first = false;
                        continue;
                    }
                    first = false;
                    String[] parts = line.split(",", -1);
                    if (parts.length < 6) {
                        skipped++;
                        errors.append("Not enough columns: ").append(line).append('\n');
                        continue;
                    }
                    String sid = parts[0].trim();
                    String name = parts[1].trim();
                    String dob = parts[2].trim();
                    String deptCode = parts[3].trim();
                    String email = parts[4].trim();
                    int level;
                    try {
                        level = Integer.parseInt(parts[5].trim());
                    } catch (NumberFormatException ex) {
                        skipped++;
                        errors.append("Bad level: ").append(line).append('\n');
                        continue;
                    }
                    String password = parts.length > 6 && !parts[6].trim().isEmpty()
                            ? parts[6].trim() : "student";
                    String deptName = departmentName(conn, deptCode);
                    if (deptName == null) {
                        skipped++;
                        errors.append("Unknown department ").append(deptCode).append('\n');
                        continue;
                    }
                    if (sid.isEmpty() || name.isEmpty()) {
                        skipped++;
                        errors.append("Missing SID or name: ").append(line).append('\n');
                        continue;
                    }

                    int changed;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT IGNORE INTO stureg (sid, sname, dob, dept, email, level, cgpa, dept_code) "
                            + "VALUES (?, ?, ?, ?, ?, ?, 0.00, ?)")) {
                        ps.setString(1, sid);
                        ps.setString(2, name);
                        ps.setString(3, dob);
                        ps.setString(4, deptName);
                        ps.setString(5, email.isEmpty() ? null : email);
                        ps.setInt(6, level);
                        ps.setString(7, deptCode);
                        changed = ps.executeUpdate();
                    }
                    if (changed == 0) {
                        skipped++;
                        errors.append("Duplicate SID/email: ").append(sid).append('\n');
                        continue;
                    }
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT IGNORE INTO login (username, password, email, role, linked_id, dept_code) "
                            + "VALUES (?, ?, ?, 'student', ?, ?)")) {
                        ps.setString(1, sid);
                        ps.setString(2, PasswordUtil.hash(password));
                        ps.setString(3, email.isEmpty() ? null : email);
                        ps.setString(4, sid);
                        ps.setString(5, deptCode);
                        ps.executeUpdate();
                    }
                    imported++;
                }
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
            Audit.log("STUDENT_IMPORT", "stureg", file.getName(),
                    imported + " imported, " + skipped + " skipped");
            String message = "Imported " + imported + " student(s), skipped " + skipped + ".";
            if (errors.length() > 0) {
                message += "\n\nFirst issues:\n" + firstLines(errors.toString(), 8);
            }
            JOptionPane.showMessageDialog(parent, message, "CSV Import", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent, "Import failed: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String departmentName(Connection conn, String code) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("SELECT dname FROM department WHERE dcode=?")) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static String firstLines(String text, int max) {
        String[] lines = text.split("\n");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(max, lines.length); i++) {
            sb.append(lines[i]).append('\n');
        }
        return sb.toString();
    }
}
