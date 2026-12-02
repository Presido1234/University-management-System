package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class SessionPanel extends ModulePanel {

    public SessionPanel() {
        super("Academic Sessions", "Manage academic sessions (e.g. 2025/2026) and the current session.",
                new String[]{"Session", "Start Date", "End Date", "Status"}, "academic_sessions");
        if (admin) {
            action("Add Session", false, e -> addSession());
            action("Edit", false, e -> editSession());
            action("Set Current", false, e -> setCurrent());
            action("Delete", true, e -> deleteSession());
        }
        refresh();
    }

    @Override
    protected void load() {
        String sql = "SELECT code, start_date, end_date, is_current FROM academic_session ORDER BY code DESC";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{rs.getString("code"), rs.getString("start_date"),
                    rs.getString("end_date"), rs.getInt("is_current") == 1 ? "CURRENT" : "-"});
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load academic sessions: " + e.getMessage());
        }
    }

    private void addSession() {
        JTextField code = UiFactory.textField();
        JTextField start = UiFactory.textField();
        JTextField end = UiFactory.textField();
        Values values = showForm("Add Academic Session", code, start, end);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO academic_session (code, start_date, end_date, is_current) VALUES (?, ?, ?, 0)")) {
            ps.setString(1, values.code);
            ps.setString(2, values.start);
            ps.setString(3, values.end);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not add session: " + e.getMessage());
        }
    }

    private void editSession() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String originalCode = String.valueOf(model.getValueAt(row, 0));
        JTextField code = UiFactory.textField();
        JTextField start = UiFactory.textField();
        JTextField end = UiFactory.textField();
        code.setText(originalCode);
        start.setText(nullToEmpty(model.getValueAt(row, 1)));
        end.setText(nullToEmpty(model.getValueAt(row, 2)));

        Values values = showForm("Edit Academic Session", code, start, end);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE academic_session SET code=?, start_date=?, end_date=? WHERE code=?")) {
                ps.setString(1, values.code);
                ps.setString(2, values.start);
                ps.setString(3, values.end);
                ps.setString(4, originalCode);
                ps.executeUpdate();
            }
            if (!originalCode.equalsIgnoreCase(values.code)) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE academic_semester SET session_code=? WHERE session_code=?")) {
                    ps.setString(1, values.code);
                    ps.setString(2, originalCode);
                    ps.executeUpdate();
                }
            }
            conn.commit();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update session: " + e.getMessage());
        }
    }

    private void setCurrent() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String code = String.valueOf(model.getValueAt(row, 0));
        try {
            AcademicCalendar.setCurrentSession(code);
            refresh();
            UiFactory.info(this, "Current session set to " + code + ".");
        } catch (SQLException e) {
            UiFactory.error(this, "Could not set current session: " + e.getMessage());
        }
    }

    private void deleteSession() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String code = String.valueOf(model.getValueAt(row, 0));
        if (JOptionPane.showConfirmDialog(this,
                "Delete session " + code + " and all its semester records?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM academic_semester WHERE session_code=?")) {
                ps.setString(1, code);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM academic_session WHERE code=?")) {
                ps.setString(1, code);
                ps.executeUpdate();
            }
            conn.commit();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not delete session: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select an academic session first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private static String nullToEmpty(Object value) {
        return value == null ? "" : value.toString();
    }

    private Values showForm(String title, JTextField code, JTextField start, JTextField end) {
        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "Session (e.g. 2025/2026)", code);
        UiFactory.addFormRow(form, "Start Date", start);
        UiFactory.addFormRow(form, "End Date", end);

        if (JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return null;
        }
        if (code.getText().trim().isEmpty()) {
            UiFactory.info(this, "Session name is required.");
            return null;
        }
        return new Values(code.getText().trim(), start.getText().trim(), end.getText().trim());
    }

    private static final class Values {

        final String code;
        final String start;
        final String end;

        Values(String code, String start, String end) {
            this.code = code;
            this.start = start;
            this.end = end;
        }
    }
}
