package uni;

import java.awt.Font;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

/** Lets a lecturer record CA and exam scores for their own courses (requirements F7, F9). */
public class ScoreEntryPanel extends ModulePanel {

    private static final String[] COLUMNS = {"SID", "Student", "Units", "CA", "Exam", "Total",
        "Grade", "Point", "Status"};

    private final JComboBox<String> courseCombo = new JComboBox<>();

    public ScoreEntryPanel() {
        super("Score Entry",
                "Enter CA and exam scores for students in your assigned courses.",
                COLUMNS, "scores");
        courseCombo.setFont(UiTheme.font(Font.PLAIN, 13f));
        loadCourses();
        actions.add(filterLabel("Course:"), 0);
        actions.add(courseCombo, 1);
        courseCombo.addActionListener(e -> refresh());
        action("Load", false, e -> refresh());
        action("Enter Scores", false, e -> enterScores());
        action("Submit Results", false, e -> submitAll());
        refresh();
    }

    @Override
    protected void load() {
        loadRows();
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

    private void loadRows() {
        if (courseCombo.getItemCount() == 0) {
            return;
        }
        String session = AcademicCalendar.currentSessionCode();
        int semester = AcademicCalendar.currentSemester();
        String course = selectedCourseCode();
        String sql = "SELECT r.sid, COALESCE(s.sname,'') AS sname, r.units, "
                + "x.ca_score, x.exam_score, x.total, x.grade, x.grade_point, x.status "
                + "FROM course_registration r "
                + "LEFT JOIN stureg s ON s.sid=r.sid "
                + "LEFT JOIN result x ON x.sid=r.sid AND x.ccode=r.ccode "
                + "AND x.session_code=r.session_code AND x.semester=r.semester "
                + "WHERE r.ccode=? AND r.session_code=? AND r.semester=? AND r.status='approved' "
                + "ORDER BY r.sid";
        model.setRowCount(0);
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, course);
            ps.setString(2, session);
            ps.setInt(3, semester);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getString("sid"), rs.getString("sname"),
                        rs.getInt("units"), number(rs.getObject("ca_score")),
                        number(rs.getObject("exam_score")), number(rs.getObject("total")),
                        text(rs.getObject("grade")), number(rs.getObject("grade_point")),
                        text(rs.getObject("status"))});
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load scores: " + e.getMessage());
        }
    }

    private void enterScores() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String status = String.valueOf(model.getValueAt(row, 8));
        if ("published".equalsIgnoreCase(status)) {
            UiFactory.info(this, "Published results cannot be changed. Ask the administrator to reopen them.");
            return;
        }
        String sid = String.valueOf(model.getValueAt(row, 0));
        int units = parseInt(String.valueOf(model.getValueAt(row, 2)));
        JTextField ca = UiFactory.textField();
        JTextField exam = UiFactory.textField();
        ca.setText(dashToZero(String.valueOf(model.getValueAt(row, 3))));
        exam.setText(dashToZero(String.valueOf(model.getValueAt(row, 4))));

        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "CA score (0 - " + (int) Results.CA_MAX + ")", ca);
        UiFactory.addFormRow(form, "Exam score (0 - " + (int) Results.EXAM_MAX + ")", exam);

        if (JOptionPane.showConfirmDialog(this, form, "Scores for " + sid,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        double caValue;
        double examValue;
        try {
            caValue = Double.parseDouble(ca.getText().trim());
            examValue = Double.parseDouble(exam.getText().trim());
            if (caValue < 0 || caValue > Results.CA_MAX || examValue < 0 || examValue > Results.EXAM_MAX) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            UiFactory.info(this, "CA must be 0 - " + (int) Results.CA_MAX + " and Exam 0 - "
                    + (int) Results.EXAM_MAX + ".");
            return;
        }
        String session = AcademicCalendar.currentSessionCode();
        int semester = AcademicCalendar.currentSemester();
        String course = selectedCourseCode();
        double total = caValue + examValue;
        String grade = Results.grade(total);
        double point = Results.gradePoint(total);

        String sql = "INSERT INTO result (sid, ccode, session_code, semester, level, units, "
                + "ca_score, exam_score, total, grade, grade_point, status, submitted_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'draft', NULL) "
                + "ON DUPLICATE KEY UPDATE ca_score=?, exam_score=?, total=?, grade=?, grade_point=?, "
                + "units=?, status=IF(status='published', status, 'draft')";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, sid);
            ps.setString(i++, course);
            ps.setString(i++, session);
            ps.setInt(i++, semester);
            ps.setInt(i++, levelOf(sid));
            ps.setInt(i++, units);
            ps.setDouble(i++, caValue);
            ps.setDouble(i++, examValue);
            ps.setDouble(i++, total);
            ps.setString(i++, grade);
            ps.setDouble(i++, point);
            ps.setDouble(i++, caValue);
            ps.setDouble(i++, examValue);
            ps.setDouble(i++, total);
            ps.setString(i++, grade);
            ps.setDouble(i++, point);
            ps.setInt(i, units);
            ps.executeUpdate();
            Audit.log("SCORE_ENTRY", "result", sid + "/" + course,
                    "CA=" + caValue + " Exam=" + examValue + " Total=" + total + " Grade=" + grade);
            Results.recomputeAll(session, semester);
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not save score: " + e.getMessage());
        }
    }

    private void submitAll() {
        String session = AcademicCalendar.currentSessionCode();
        int semester = AcademicCalendar.currentSemester();
        String course = selectedCourseCode();
        if (course.isEmpty()) {
            return;
        }
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        String sql = "UPDATE result SET status='submitted', submitted_by=?, submitted_at=? "
                + "WHERE ccode=? AND session_code=? AND semester=? AND status='draft'";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, Session.username);
            ps.setString(2, now);
            ps.setString(3, course);
            ps.setString(4, session);
            ps.setInt(5, semester);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                UiFactory.info(this, "There are no draft results to submit for " + course + ".");
                return;
            }
            Audit.log("RESULT_SUBMIT", "result", course, updated + " result(s) submitted to HOD");
            refresh();
            UiFactory.info(this, updated + " result(s) submitted for approval.");
        } catch (SQLException e) {
            UiFactory.error(this, "Could not submit results: " + e.getMessage());
        }
    }

    private int levelOf(String sid) {
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("SELECT level FROM stureg WHERE sid=?")) {
            ps.setString(1, sid);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ignored) {
            return 0;
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a student row first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private String selectedCourseCode() {
        String item = String.valueOf(courseCombo.getSelectedItem());
        if (item == null) {
            return "";
        }
        int dash = item.indexOf(" - ");
        return dash > 0 ? item.substring(0, dash) : item;
    }

    private static JLabel filterLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(Font.PLAIN, 12f));
        label.setForeground(UiTheme.MUTED);
        return label;
    }

    private static String number(Object value) {
        return value == null ? "-" : String.format(Locale.US, "%.2f", ((Number) value).doubleValue());
    }

    private static String text(Object value) {
        return value == null ? "-" : value.toString();
    }

    private static String dashToZero(String value) {
        return "-".equals(value) ? "0" : value;
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value.replaceAll("[^0-9-]", ""));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }
}
