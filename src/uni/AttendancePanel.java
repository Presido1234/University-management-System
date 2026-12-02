package uni;

import java.awt.Font;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;

/** Records and views class attendance (requirement F6). */
public class AttendancePanel extends ModulePanel {

    private static final String[] STAFF_COLUMNS = {"SID", "Student", "Status"};
    private static final String[] STUDENT_COLUMNS = {"Course", "Course Name", "Date", "Status"};

    private final boolean teaching = Session.isTeaching();
    private final JComboBox<String> courseCombo = new JComboBox<>();
    private final JTextField dateField = UiFactory.textField();

    public AttendancePanel() {
        super("Attendance",
                Session.isTeaching() ? "Record attendance for students in your assigned courses."
                        : "View the attendance recorded for your courses.",
                Session.isTeaching() ? STAFF_COLUMNS : STUDENT_COLUMNS, "attendance");
        dateField.setText(LocalDate.now().toString());

        if (teaching) {
            courseCombo.setFont(UiTheme.font(Font.PLAIN, 13f));
            loadCourses();
            actions.add(filterLabel("Course:"), 0);
            actions.add(courseCombo, 1);
            actions.add(filterLabel("Date:"), 2);
            actions.add(dateField, 3);
            courseCombo.addActionListener(e -> loadForDate());
            action("Load", false, e -> loadForDate());
            action("Mark Present", false, e -> markSelected("present"));
            action("Mark Absent", true, e -> markSelected("absent"));
            action("Save", false, e -> save());
        }
        refresh();
    }

    @Override
    protected void load() {
        if (teaching) {
            loadForDate();
        } else {
            loadStudent();
        }
    }

    private void loadCourses() {
        boolean hod = Session.isHod();
        String sql = hod
                ? "SELECT ccode, cname FROM course WHERE dept_code=? ORDER BY ccode"
                : "SELECT ccode, cname FROM course WHERE lecturer_tid=? "
                + "AND allocation_status='approved' ORDER BY ccode";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hod ? Session.departmentCode : Session.staffId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    courseCombo.addItem(rs.getString("ccode") + " - " + rs.getString("cname"));
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load your courses: " + e.getMessage());
        }
    }

    private void loadForDate() {
        if (courseCombo.getItemCount() == 0) {
            return;
        }
        String session = AcademicCalendar.currentSessionCode();
        int semester = AcademicCalendar.currentSemester();
        String date = dateField.getText().trim();
        if (session == null || date.isEmpty()) {
            return;
        }
        String course = selectedCourseCode();
        String sql = "SELECT r.sid, COALESCE(s.sname,'') AS sname, "
                + "COALESCE(a.status,'present') AS status "
                + "FROM course_registration r "
                + "LEFT JOIN stureg s ON s.sid=r.sid "
                + "LEFT JOIN attendance a ON a.sid=r.sid AND a.ccode=r.ccode "
                + "AND a.session_code=r.session_code AND a.semester=r.semester AND a.class_date=? "
                + "WHERE r.ccode=? AND r.session_code=? AND r.semester=? AND r.status='approved' "
                + "ORDER BY r.sid";
        model.setRowCount(0);
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, date);
            ps.setString(2, course);
            ps.setString(3, session);
            ps.setInt(4, semester);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getString("sid"), rs.getString("sname"),
                        rs.getString("status")});
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load attendance: " + e.getMessage());
        }
    }

    private void markSelected(String status) {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiFactory.info(this, "Select a student row first.");
            return;
        }
        model.setValueAt(status, table.convertRowIndexToModel(row), 2);
    }

    private void save() {
        if (model.getRowCount() == 0) {
            UiFactory.info(this, "There is nothing to save. Load a class first.");
            return;
        }
        String session = AcademicCalendar.currentSessionCode();
        int semester = AcademicCalendar.currentSemester();
        String date = dateField.getText().trim();
        String course = selectedCourseCode();
        String sql = "INSERT INTO attendance (sid, ccode, session_code, semester, class_date, "
                + "status, recorded_by) VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE status=?, recorded_by=?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int row = 0; row < model.getRowCount(); row++) {
                String sid = String.valueOf(model.getValueAt(row, 0));
                String status = String.valueOf(model.getValueAt(row, 2));
                ps.setString(1, sid);
                ps.setString(2, course);
                ps.setString(3, session);
                ps.setInt(4, semester);
                ps.setString(5, date);
                ps.setString(6, status);
                ps.setString(7, Session.username);
                ps.setString(8, status);
                ps.setString(9, Session.username);
                ps.addBatch();
            }
            ps.executeBatch();
            Audit.log("ATTENDANCE_SAVE", "attendance", course,
                    date + " (" + model.getRowCount() + " students)");
            UiFactory.info(this, "Attendance saved.");
        } catch (SQLException e) {
            UiFactory.error(this, "Could not save attendance: " + e.getMessage());
        }
    }

    private void loadStudent() {
        String sql = "SELECT a.ccode, COALESCE(c.cname,'') AS cname, a.class_date, a.status "
                + "FROM attendance a LEFT JOIN course c ON c.ccode=a.ccode "
                + "WHERE a.sid=? ORDER BY a.class_date DESC, a.ccode";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, Session.username);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getString("ccode"), rs.getString("cname"),
                        rs.getString("class_date"), rs.getString("status")});
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load your attendance: " + e.getMessage());
        }
    }

    private String selectedCourseCode() {
        String item = String.valueOf(courseCombo.getSelectedItem());
        int dash = item.indexOf(" - ");
        return dash > 0 ? item.substring(0, dash) : item;
    }

    private static JLabel filterLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(Font.PLAIN, 12f));
        label.setForeground(UiTheme.MUTED);
        return label;
    }
}
