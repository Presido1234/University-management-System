package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.JOptionPane;

/** HOD approval of lecturer-submitted results (requirement F9). */
public class ResultApprovalPanel extends ModulePanel {

    private static final String[] COLUMNS = {"SID", "Student", "Course", "Course Name", "CA",
        "Exam", "Total", "Grade", "Session", "Semester", "Status"};

    public ResultApprovalPanel() {
        super("Result Approvals",
                "Approve or return results submitted by lecturers in your department.",
                COLUMNS, "result_approvals");
        action("Approve", false, e -> decide("approved"));
        action("Return", true, e -> decide("returned"));
        refresh();
    }

    @Override
    protected void load() {
        boolean hod = Session.isHod();
        StringBuilder sql = new StringBuilder(
                "SELECT x.sid, COALESCE(s.sname,'') AS sname, x.ccode, COALESCE(c.cname,'') AS cname, "
                + "x.ca_score, x.exam_score, x.total, x.grade, x.session_code, x.semester, x.status "
                + "FROM result x LEFT JOIN stureg s ON s.sid=x.sid "
                + "LEFT JOIN course c ON c.ccode=x.ccode "
                + "WHERE x.status IN ('submitted','approved','returned')");
        if (hod) {
            sql.append(" AND c.dept_code=?");
        }
        sql.append(" ORDER BY CASE x.status WHEN 'submitted' THEN 0 WHEN 'returned' THEN 1 ELSE 2 END, "
                + "x.session_code DESC, x.semester, x.ccode, x.sid");
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (hod) {
                ps.setString(1, Session.departmentCode);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getString("sid"), rs.getString("sname"),
                        rs.getString("ccode"), rs.getString("cname"), number(rs.getObject("ca_score")),
                        number(rs.getObject("exam_score")), number(rs.getObject("total")),
                        rs.getString("grade"), rs.getString("session_code"),
                        formatSemester(rs.getInt("semester")), rs.getString("status")});
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load results: " + e.getMessage());
        }
    }

    private void decide(String status) {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String sid = String.valueOf(model.getValueAt(row, 0));
        String ccode = String.valueOf(model.getValueAt(row, 2));
        String session = String.valueOf(model.getValueAt(row, 8));
        int semester = AcademicCalendar.semesterValue(String.valueOf(model.getValueAt(row, 9)));
        String current = String.valueOf(model.getValueAt(row, 10));
        if (!"submitted".equalsIgnoreCase(current)) {
            UiFactory.info(this, "Only submitted results can be approved or returned.");
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                capitalize(status) + " result " + ccode + " for " + sid + "?",
                "Confirm " + capitalize(status), JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE result SET status=?, approved_by=?, approved_at=? "
                        + "WHERE sid=? AND ccode=? AND session_code=? AND semester=?")) {
            ps.setString(1, status);
            ps.setString(2, Session.username);
            ps.setString(3, now);
            ps.setString(4, sid);
            ps.setString(5, ccode);
            ps.setString(6, session);
            ps.setInt(7, semester);
            ps.executeUpdate();
            Audit.log("RESULT_" + status.toUpperCase(), "result", sid + "/" + ccode,
                    "Session " + session + " semester " + semester);
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update result: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a result first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private static String capitalize(String value) {
        return value.substring(0, 1).toUpperCase() + value.substring(1);
    }

    private static String number(Object value) {
        return value == null ? "-" : String.format(Locale.US, "%.2f", ((Number) value).doubleValue());
    }

    private static String formatSemester(int semester) {
        return semester == 2 ? "2nd" : "1st";
    }
}
