package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.swing.JOptionPane;

/** Approves or returns student course registrations (requirements F5, F9). */
public class RegistrationApprovalPanel extends ModulePanel {

    private static final String[] COLUMNS = {"SID", "Student", "Course", "Course Name", "Level",
        "Session", "Semester", "Units", "Status"};

    public RegistrationApprovalPanel() {
        super("Registration Approvals",
                "Approve or return pending course registrations for your department.",
                COLUMNS, "registration_approvals");
        action("Approve", false, e -> decide("approved"));
        action("Return", true, e -> decide("returned"));
        refresh();
    }

    @Override
    protected void load() {
        boolean hod = Session.isHod();
        StringBuilder sql = new StringBuilder(
                "SELECT r.sid, COALESCE(s.sname,'') AS sname, r.ccode, COALESCE(c.cname,'') AS cname, "
                + "r.level, r.session_code, r.semester, r.units, r.status "
                + "FROM course_registration r "
                + "LEFT JOIN stureg s ON s.sid=r.sid "
                + "LEFT JOIN course c ON c.ccode=r.ccode WHERE 1=1");
        if (hod) {
            sql.append(" AND (c.dept_code=? OR s.dept_code=?)");
        }
        sql.append(" ORDER BY CASE WHEN r.status='pending' THEN 0 ELSE 1 END, "
                + "r.session_code DESC, r.semester, r.sid, r.ccode");
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (hod) {
                ps.setString(1, Session.departmentCode);
                ps.setString(2, Session.departmentCode);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getString("sid"), rs.getString("sname"),
                        rs.getString("ccode"), rs.getString("cname"), rs.getInt("level"),
                        rs.getString("session_code"), formatSemester(rs.getInt("semester")),
                        rs.getInt("units"), rs.getString("status")});
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load registrations: " + e.getMessage());
        }
    }

    private void decide(String status) {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String sid = String.valueOf(model.getValueAt(row, 0));
        String ccode = String.valueOf(model.getValueAt(row, 2));
        String session = String.valueOf(model.getValueAt(row, 5));
        int semester = AcademicCalendar.semesterValue(String.valueOf(model.getValueAt(row, 6)));
        String current = String.valueOf(model.getValueAt(row, 8));
        if (!"pending".equalsIgnoreCase(current)) {
            UiFactory.info(this, "Only pending registrations can be changed.");
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                capitalize(status) + " registration of " + ccode + " for " + sid + "?",
                "Confirm " + capitalize(status), JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE course_registration SET status=?, approved_by=?, approved_at=? "
                        + "WHERE sid=? AND ccode=? AND session_code=? AND semester=?")) {
            ps.setString(1, status);
            ps.setString(2, Session.username);
            ps.setString(3, LocalDate.now().toString());
            ps.setString(4, sid);
            ps.setString(5, ccode);
            ps.setString(6, session);
            ps.setInt(7, semester);
            ps.executeUpdate();
            Audit.log("REGISTRATION_" + status.toUpperCase(), "course_registration",
                    sid + "/" + ccode, "Session " + session + " semester " + semester);
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update registration: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a registration first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private static String capitalize(String value) {
        return value.substring(0, 1).toUpperCase() + value.substring(1);
    }

    private static String formatSemester(int semester) {
        return semester == 2 ? "2nd" : "1st";
    }
}
