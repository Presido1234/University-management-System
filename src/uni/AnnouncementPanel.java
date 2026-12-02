package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** Publishes and displays announcements (requirement F13). */
public class AnnouncementPanel extends ModulePanel {

    private static final String[] COLUMNS = {"ID", "Title", "Audience", "Value", "Created By", "Created At"};
    private static final String[] AUDIENCES = {"all", "role", "department", "level"};

    public AnnouncementPanel() {
        super("Announcements", (Session.isAdmin() || Session.isLecturer())
                ? "Publish notices to everyone or to a selected group."
                : (Session.isStudent() ? "Notices published to you by the university."
                        : "Notices published by the university."),
                COLUMNS, "announcements");
        if (Session.isAdmin() || Session.isLecturer()) {
            action("New Announcement", false, e -> create());
            action("View", false, e -> view());
            action("Delete", true, e -> delete());
        } else {
            action("View", false, e -> view());
        }
        refresh();
    }

    @Override
    protected void load() {
        StringBuilder sql = new StringBuilder(
                "SELECT id, title, body, audience_type, audience_value, created_by, created_at FROM announcement");
        if (Session.isStudent()) {
            sql.append(" WHERE audience_type='all' "
                    + "OR (audience_type='role' AND audience_value=?) "
                    + "OR (audience_type='department' AND audience_value=?) "
                    + "OR (audience_type='level' AND audience_value=?) "
                    + "OR (audience_type='user' AND audience_value=?)");
        }
        sql.append(" ORDER BY created_at DESC, id DESC");
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (Session.isStudent()) {
                ps.setString(1, Session.role);
                ps.setString(2, Session.departmentCode == null ? "" : Session.departmentCode);
                ps.setString(3, String.valueOf(studentLevel()));
                ps.setString(4, Session.username);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getInt("id"), rs.getString("title"),
                        rs.getString("audience_type"), nullToDash(rs.getString("audience_value")),
                        rs.getString("created_by"), rs.getString("created_at")});
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load announcements: " + e.getMessage());
        }
    }

    private void create() {
        JTextField title = UiFactory.textField();
        JTextArea body = new JTextArea(6, 30);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        JComboBox<String> audience = new JComboBox<>(AUDIENCES);
        JTextField value = UiFactory.textField();

        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "Title", title);
        UiFactory.addFormRow(form, "Audience", audience);
        UiFactory.addFormRow(form, "Audience Value", value);
        UiFactory.addFormRow(form, "Message", new JScrollPane(body));

        if (JOptionPane.showConfirmDialog(this, form, "New Announcement",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        String titleText = title.getText().trim();
        String bodyText = body.getText().trim();
        String type = String.valueOf(audience.getSelectedItem());
        String audienceValue = value.getText().trim();
        if (titleText.isEmpty() || bodyText.isEmpty()) {
            UiFactory.info(this, "A title and message are required.");
            return;
        }
        if (!"all".equals(type) && audienceValue.isEmpty()) {
            UiFactory.info(this, "Enter the role, department code or level this notice targets.");
            return;
        }
        if ("all".equals(type)) {
            audienceValue = null;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO announcement (title, body, audience_type, audience_value, created_by) "
                        + "VALUES (?, ?, ?, ?, ?)")) {
            ps.setString(1, titleText);
            ps.setString(2, bodyText);
            ps.setString(3, type);
            ps.setString(4, audienceValue);
            ps.setString(5, Session.username);
            ps.executeUpdate();
            Audit.log("ANNOUNCEMENT_CREATE", "announcement", titleText, type + " " + audienceValue);
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not publish announcement: " + e.getMessage());
        }
    }

    private void view() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        int id = Integer.parseInt(String.valueOf(model.getValueAt(row, 0)));
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "SELECT title, body, created_by, created_at FROM announcement WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    JTextArea area = new JTextArea(rs.getString("body"), 12, 40);
                    area.setLineWrap(true);
                    area.setWrapStyleWord(true);
                    area.setEditable(false);
                    JOptionPane.showMessageDialog(this, new JScrollPane(area),
                            rs.getString("title") + " - " + rs.getString("created_by"),
                            JOptionPane.INFORMATION_MESSAGE);
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not open announcement: " + e.getMessage());
        }
    }

    private void delete() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        int id = Integer.parseInt(String.valueOf(model.getValueAt(row, 0)));
        if (JOptionPane.showConfirmDialog(this, "Delete this announcement?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("DELETE FROM announcement WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            Audit.log("ANNOUNCEMENT_DELETE", "announcement", String.valueOf(id), null);
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not delete announcement: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select an announcement first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private static int studentLevel() {
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("SELECT level FROM stureg WHERE sid=?")) {
            ps.setString(1, Session.username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ignored) {
            return 0;
        }
    }

    private static String nullToDash(String value) {
        return value == null || value.trim().isEmpty() ? "-" : value;
    }
}
