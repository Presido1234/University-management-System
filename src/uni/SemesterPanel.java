package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class SemesterPanel extends ModulePanel {

    public SemesterPanel() {
        super("Semesters", "Manage semesters per session, the current semester and registration windows.",
                new String[]{"Session", "Semester", "Start Date", "End Date", "Status", "Registration"},
                "semesters");
        if (admin) {
            action("Add Semester", false, e -> addSemester());
            action("Edit", false, e -> editSemester());
            action("Set Current", false, e -> setCurrent());
            action("Toggle Registration", false, e -> toggleRegistration());
            action("Delete", true, e -> deleteSemester());
        }
        refresh();
    }

    @Override
    protected void load() {
        String sql = "SELECT session_code, semester, start_date, end_date, is_current, registration_open "
                + "FROM academic_semester ORDER BY session_code DESC, semester";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{rs.getString("session_code"),
                    AcademicCalendar.semesterLabel(rs.getInt("semester")),
                    rs.getString("start_date"), rs.getString("end_date"),
                    rs.getInt("is_current") == 1 ? "CURRENT" : "-",
                    rs.getInt("registration_open") == 1 ? "OPEN" : "CLOSED"});
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load semesters: " + e.getMessage());
        }
    }

    private void addSemester() {
        Values values = showForm("Add Semester", null);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO academic_semester "
                        + "(session_code, semester, start_date, end_date, is_current, registration_open) "
                        + "VALUES (?, ?, ?, ?, 0, 1)")) {
            ps.setString(1, values.sessionCode);
            ps.setInt(2, values.semester);
            ps.setString(3, values.start);
            ps.setString(4, values.end);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not add semester: " + e.getMessage());
        }
    }

    private void editSemester() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String originalSession = String.valueOf(model.getValueAt(row, 0));
        int originalSemester = AcademicCalendar.semesterValue(String.valueOf(model.getValueAt(row, 1)));
        Values values = showForm("Edit Semester", new Prefill(originalSession, originalSemester,
                nullToEmpty(model.getValueAt(row, 2)), nullToEmpty(model.getValueAt(row, 3))));
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE academic_semester SET session_code=?, semester=?, start_date=?, end_date=? "
                        + "WHERE session_code=? AND semester=?")) {
            ps.setString(1, values.sessionCode);
            ps.setInt(2, values.semester);
            ps.setString(3, values.start);
            ps.setString(4, values.end);
            ps.setString(5, originalSession);
            ps.setInt(6, originalSemester);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update semester: " + e.getMessage());
        }
    }

    private void setCurrent() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String session = String.valueOf(model.getValueAt(row, 0));
        int semester = AcademicCalendar.semesterValue(String.valueOf(model.getValueAt(row, 1)));
        try {
            AcademicCalendar.setCurrentSemester(session, semester);
            refresh();
            UiFactory.info(this, "Current semester set to " + session + " - "
                    + AcademicCalendar.semesterLabel(semester) + ".");
        } catch (SQLException e) {
            UiFactory.error(this, "Could not set current semester: " + e.getMessage());
        }
    }

    private void toggleRegistration() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String session = String.valueOf(model.getValueAt(row, 0));
        int semester = AcademicCalendar.semesterValue(String.valueOf(model.getValueAt(row, 1)));
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE academic_semester SET registration_open = 1 - registration_open "
                        + "WHERE session_code=? AND semester=?")) {
            ps.setString(1, session);
            ps.setInt(2, semester);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update registration window: " + e.getMessage());
        }
    }

    private void deleteSemester() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String session = String.valueOf(model.getValueAt(row, 0));
        int semester = AcademicCalendar.semesterValue(String.valueOf(model.getValueAt(row, 1)));
        if (JOptionPane.showConfirmDialog(this,
                "Delete " + session + " - " + AcademicCalendar.semesterLabel(semester) + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM academic_semester WHERE session_code=? AND semester=?")) {
            ps.setString(1, session);
            ps.setInt(2, semester);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not delete semester: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a semester first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private static String nullToEmpty(Object value) {
        return value == null ? "" : value.toString();
    }

    private Values showForm(String title, Prefill prefill) {
        JComboBox<String> session = new JComboBox<>();
        for (String code : AcademicCalendar.sessionCodes()) {
            session.addItem(code);
        }
        JComboBox<String> semester = new JComboBox<>(new String[]{"1st Semester", "2nd Semester"});
        JTextField start = UiFactory.textField();
        JTextField end = UiFactory.textField();

        if (prefill != null) {
            session.setSelectedItem(prefill.sessionCode);
            semester.setSelectedIndex(prefill.semester == 2 ? 1 : 0);
            start.setText(prefill.start);
            end.setText(prefill.end);
        }

        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "Academic Session", session);
        UiFactory.addFormRow(form, "Semester", semester);
        UiFactory.addFormRow(form, "Start Date", start);
        UiFactory.addFormRow(form, "End Date", end);

        if (JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return null;
        }
        if (session.getSelectedItem() == null) {
            UiFactory.info(this, "Create an academic session first.");
            return null;
        }
        return new Values((String) session.getSelectedItem(),
                semester.getSelectedIndex() == 1 ? 2 : 1,
                start.getText().trim(), end.getText().trim());
    }

    private static final class Prefill {

        final String sessionCode;
        final int semester;
        final String start;
        final String end;

        Prefill(String sessionCode, int semester, String start, String end) {
            this.sessionCode = sessionCode;
            this.semester = semester;
            this.start = start;
            this.end = end;
        }
    }

    private static final class Values {

        final String sessionCode;
        final int semester;
        final String start;
        final String end;

        Values(String sessionCode, int semester, String start, String end) {
            this.sessionCode = sessionCode;
            this.semester = semester;
            this.start = start;
            this.end = end;
        }
    }
}
