package uni;

import java.awt.Font;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class ResultPanel extends ModulePanel {

    private static final String[] ADMIN_COLUMNS = {"SID", "Student", "Course Code", "Course Name",
        "Units", "CA", "Exam", "Total", "Grade", "Point", "Session", "Semester", "Status"};
    private static final String[] STUDENT_COLUMNS = {"Course Code", "Course Name", "Units",
        "CA", "Exam", "Total", "Grade", "Point", "Session", "Semester"};

    private final JComboBox<String> sessionFilter = new JComboBox<>();
    private final JComboBox<String> semesterFilter = UiFactory.semesterCombo();
    private final JLabel summary = new JLabel();

    public ResultPanel() {
        super("Results",
                Session.isAdmin() ? "Enter exam scores and compute semester GPA and CGPA."
                        : "View your results, grade points and GPA.",
                Session.isAdmin() ? ADMIN_COLUMNS : STUDENT_COLUMNS, "results");

        if (admin) {
            sessionFilter.setFont(UiTheme.font(Font.PLAIN, 13f));
            sessionFilter.addItem("All Sessions");
            for (String code : AcademicCalendar.sessionCodes()) {
                sessionFilter.addItem(code);
            }
            sessionFilter.setSelectedItem(AcademicCalendar.currentSessionCode());
            semesterFilter.setSelectedIndex(AcademicCalendar.currentSemester() == 2 ? 2 : 1);

            actions.add(filterLabel("Session:"), 0);
            actions.add(sessionFilter, 1);
            actions.add(filterLabel("Semester:"), 2);
            actions.add(semesterFilter, 3);
            sessionFilter.addActionListener(e -> refresh());
            semesterFilter.addActionListener(e -> refresh());

            action("Publish Results", false, e -> publishResults());
            action("Compute GPA/CGPA", false, e -> computeAll());
            action("Delete Result", true, e -> deleteResult());
        } else {
            summary.setFont(UiTheme.font(Font.BOLD, 12f));
            summary.setForeground(UiTheme.ACCENT_DARK);
            actions.add(summary, 0);
            action("Print Result Slip", false, e -> printSlip());
        }
        refresh();
    }

    private static JLabel filterLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(Font.PLAIN, 12f));
        label.setForeground(UiTheme.MUTED);
        return label;
    }

    @Override
    protected void load() {
        if (admin) {
            loadAdmin();
        } else {
            loadStudent();
        }
    }

    private void loadAdmin() {
        String session = (String) sessionFilter.getSelectedItem();
        boolean allSessions = session == null || "All Sessions".equals(session);
        int semester = UiFactory.selectedSemester(semesterFilter);

        StringBuilder sql = new StringBuilder(
                "SELECT r.sid, COALESCE(s.sname, '') AS sname, r.ccode, COALESCE(c.cname, '') AS cname, "
                + "r.units, x.ca_score, x.exam_score, x.total, x.grade, x.grade_point, "
                + "r.session_code, r.semester, x.status FROM course_registration r "
                + "LEFT JOIN stureg s ON s.sid = r.sid "
                + "LEFT JOIN course c ON c.ccode = r.ccode "
                + "LEFT JOIN result x ON x.sid = r.sid AND x.ccode = r.ccode "
                + "AND x.session_code = r.session_code AND x.semester = r.semester WHERE 1=1");
        if (!allSessions) {
            sql.append(" AND r.session_code = ?");
        }
        if (semester != 0) {
            sql.append(" AND r.semester = ?");
        }
        sql.append(" ORDER BY r.session_code DESC, r.semester, r.sid, r.ccode");

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int index = 1;
            if (!allSessions) {
                ps.setString(index++, session);
            }
            if (semester != 0) {
                ps.setInt(index, semester);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getString("sid"), rs.getString("sname"),
                        rs.getString("ccode"), rs.getString("cname"), rs.getInt("units"),
                        number(rs.getObject("ca_score")), number(rs.getObject("exam_score")),
                        number(rs.getObject("total")), text(rs.getObject("grade")),
                        number(rs.getObject("grade_point")), rs.getString("session_code"),
                        formatSemester(rs.getInt("semester")), text(rs.getObject("status"))});
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load results: " + e.getMessage());
        }
    }

    private void loadStudent() {
        String sql = "SELECT x.ccode, COALESCE(c.cname, '') AS cname, x.units, x.ca_score, "
                + "x.exam_score, x.total, x.grade, x.grade_point, x.session_code, x.semester "
                + "FROM result x LEFT JOIN course c ON c.ccode = x.ccode "
                + "WHERE x.sid = ? AND x.status='published' "
                + "ORDER BY x.session_code DESC, x.semester, x.ccode";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, Session.username);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getString("ccode"), rs.getString("cname"),
                        rs.getInt("units"), format2(rs.getDouble("ca_score")),
                        format2(rs.getDouble("exam_score")), format2(rs.getDouble("total")),
                        rs.getString("grade"), format2(rs.getDouble("grade_point")),
                        rs.getString("session_code"), formatSemester(rs.getInt("semester"))});
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load your results: " + e.getMessage());
        }
        String session = AcademicCalendar.currentSessionCode();
        double semesterGpa = session == null ? 0
                : Results.semesterGpa(Session.username, session, AcademicCalendar.currentSemester());
        double cgpa = Results.cgpa(Session.username);
        summary.setText("Current GPA: " + format2(semesterGpa) + "  |  CGPA: " + format2(cgpa));
    }

    private void printSlip() {
        if (model.getRowCount() == 0) {
            UiFactory.info(this, "There are no published results to print yet.");
            return;
        }
        String session = AcademicCalendar.currentSessionCode();
        double semesterGpa = session == null ? 0
                : Results.semesterGpa(Session.username, session, AcademicCalendar.currentSemester());
        double cgpa = Results.cgpa(Session.username);
        String name = Session.displayName != null ? Session.displayName : Session.username;

        List<String> lines = new ArrayList<>();
        lines.add("Statement of Results");
        lines.add("");
        lines.add("Student: " + name + " (" + Session.username + ")");
        lines.add("Department: " + (Session.departmentCode == null ? "-" : Session.departmentCode));
        lines.add("Session: " + (session == null ? "-" : session)
                + " - " + AcademicCalendar.semesterLabel(AcademicCalendar.currentSemester()));
        lines.add("");
        lines.add("Code     Units  CA     Exam   Total  Grade  Point");
        for (int row = 0; row < model.getRowCount(); row++) {
            lines.add(String.format(Locale.US, "%-8s %-5s %-6s %-6s %-6s %-5s %s",
                    model.getValueAt(row, 0), model.getValueAt(row, 2), model.getValueAt(row, 3),
                    model.getValueAt(row, 4), model.getValueAt(row, 5), model.getValueAt(row, 6),
                    model.getValueAt(row, 7)));
        }
        lines.add("");
        lines.add("Current Semester GPA: " + format2(semesterGpa));
        lines.add("Cumulative GPA (CGPA): " + format2(cgpa));
        lines.add("");
        lines.add("Generated by the University Management System.");
        try {
            java.nio.file.Path pdf = PdfDocuments.writeToDesktop(
                    "ResultSlip_" + safe(Session.username) + ".pdf", "Result Slip", lines);
            UiFactory.info(this, "Result slip saved to:\n" + pdf);
        } catch (Exception e) {
            UiFactory.error(this, "Could not create result slip: " + e.getMessage());
        }
    }

    private static String safe(String value) {
        return value == null ? "student" : value.replaceAll("[^A-Za-z0-9_-]", "_");
    }

    private void enterScores() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String sid = String.valueOf(model.getValueAt(row, 0));
        String ccode = String.valueOf(model.getValueAt(row, 2));
        int units = parseInt(String.valueOf(model.getValueAt(row, 4)));
        String session = String.valueOf(model.getValueAt(row, 10));
        int semester = AcademicCalendar.semesterValue(String.valueOf(model.getValueAt(row, 11)));
        double currentCa = parseDouble(String.valueOf(model.getValueAt(row, 5)));
        double currentExam = parseDouble(String.valueOf(model.getValueAt(row, 6)));

        JTextField ca = UiFactory.textField();
        ca.setText(format2(currentCa));
        JTextField exam = UiFactory.textField();
        exam.setText(format2(currentExam));

        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "CA score (0 - " + (int) Results.CA_MAX + ")", ca);
        UiFactory.addFormRow(form, "Exam score (0 - " + (int) Results.EXAM_MAX + ")", exam);

        String title = "Enter Scores: " + sid + " - " + ccode;
        if (JOptionPane.showConfirmDialog(this, form, title,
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

        double total = caValue + examValue;
        String grade = Results.grade(total);
        double point = Results.gradePoint(total);
        int level = registrationLevel(sid, ccode, session, semester);

        String sql = "INSERT INTO result "
                + "(sid, ccode, session_code, semester, level, units, ca_score, exam_score, total, grade, grade_point) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE ca_score=?, exam_score=?, total=?, grade=?, "
                + "grade_point=?, level=?, units=?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            int index = 1;
            ps.setString(index++, sid);
            ps.setString(index++, ccode);
            ps.setString(index++, session);
            ps.setInt(index++, semester);
            ps.setInt(index++, level);
            ps.setInt(index++, units);
            ps.setDouble(index++, caValue);
            ps.setDouble(index++, examValue);
            ps.setDouble(index++, total);
            ps.setString(index++, grade);
            ps.setDouble(index++, point);
            ps.setDouble(index++, caValue);
            ps.setDouble(index++, examValue);
            ps.setDouble(index++, total);
            ps.setString(index++, grade);
            ps.setDouble(index++, point);
            ps.setInt(index++, level);
            ps.setInt(index, units);
            ps.executeUpdate();
            Results.recomputeAll(session, semester);
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not save scores: " + e.getMessage());
        }
    }

    private void computeAll() {
        String session = (String) sessionFilter.getSelectedItem();
        String sessionValue = (session == null || "All Sessions".equals(session)) ? null : session;
        int semester = UiFactory.selectedSemester(semesterFilter);
        Integer semesterValue = semester == 0 ? null : semester;
        try {
            Results.recomputeAll(sessionValue, semesterValue);
            refresh();
            UiFactory.info(this, "GPA and CGPA recomputed.");
        } catch (SQLException e) {
            UiFactory.error(this, "Could not compute results: " + e.getMessage());
        }
    }

    private void publishResults() {
        String session = (String) sessionFilter.getSelectedItem();
        boolean allSessions = session == null || "All Sessions".equals(session);
        int semester = UiFactory.selectedSemester(semesterFilter);

        StringBuilder sql = new StringBuilder(
                "UPDATE result SET status='published', published_by=?, "
                + "published_at=DATE_FORMAT(NOW(),'%Y-%m-%d %H:%i') "
                + "WHERE status='approved'");
        if (!allSessions) {
            sql.append(" AND session_code=?");
        }
        if (semester != 0) {
            sql.append(" AND semester=?");
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int index = 1;
            ps.setString(index++, Session.username);
            if (!allSessions) {
                ps.setString(index++, session);
            }
            if (semester != 0) {
                ps.setInt(index, semester);
            }
            int updated = ps.executeUpdate();
            if (updated == 0) {
                UiFactory.info(this, "There are no approved results waiting for publication.");
                return;
            }
            Results.recomputeAll(allSessions ? null : session, semester == 0 ? null : semester);
            Audit.log("RESULT_PUBLISH", "result", allSessions ? "all" : session,
                    updated + " result(s) published");
            refresh();
            UiFactory.info(this, updated + " result(s) published.");
        } catch (SQLException e) {
            UiFactory.error(this, "Could not publish results: " + e.getMessage());
        }
    }

    private void deleteResult() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        if ("published".equalsIgnoreCase(String.valueOf(model.getValueAt(row, 12)))) {
            UiFactory.info(this, "Published results cannot be deleted. A correction must be recorded.");
            return;
        }
        String sid = String.valueOf(model.getValueAt(row, 0));
        String ccode = String.valueOf(model.getValueAt(row, 2));
        String session = String.valueOf(model.getValueAt(row, 10));
        int semester = AcademicCalendar.semesterValue(String.valueOf(model.getValueAt(row, 11)));
        if (JOptionPane.showConfirmDialog(this, "Delete result " + ccode + " for " + sid + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM result WHERE sid=? AND ccode=? AND session_code=? AND semester=?")) {
            ps.setString(1, sid);
            ps.setString(2, ccode);
            ps.setString(3, session);
            ps.setInt(4, semester);
            ps.executeUpdate();
            Results.recomputeAll(session, semester);
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not delete result: " + e.getMessage());
        }
    }

    private int registrationLevel(String sid, String ccode, String session, int semester) {
        String sql = "SELECT level FROM course_registration "
                + "WHERE sid=? AND ccode=? AND session_code=? AND semester=?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sid);
            ps.setString(2, ccode);
            ps.setString(3, session);
            ps.setInt(4, semester);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException ignored) {
        }
        return 0;
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a result row first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private static String number(Object value) {
        if (value == null) {
            return "-";
        }
        return format2(((Number) value).doubleValue());
    }

    private static String text(Object value) {
        return value == null ? "-" : value.toString();
    }

    private static String format2(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value.replaceAll("[^0-9-]", ""));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static double parseDouble(String value) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException ex) {
            return 0.0;
        }
    }

    private static String formatSemester(int semester) {
        return semester == 2 ? "2nd" : "1st";
    }
}
