package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JOptionPane;

/** HOD approval of lecturer course allocations (PDF section 2.4). */
public class CourseAllocationPanel extends ModulePanel {

    private static final String[] COLUMNS = {"Course", "Course Name", "Department", "Level",
        "Semester", "Lecturer ID", "Lecturer", "Status"};

    public CourseAllocationPanel() {
        super("Course Allocations",
                "Approve the courses assigned to lecturers in your department.",
                COLUMNS, "course_allocations");
        action("Approve", false, e -> decide("approved"));
        action("Return", true, e -> decide("returned"));
        refresh();
    }

    @Override
    protected void load() {
        boolean hod = Session.isHod();
        StringBuilder sql = new StringBuilder(
                "SELECT c.ccode, c.cname, COALESCE(d.dname,c.dept_code) AS dept, c.level, c.semester, "
                + "c.lecturer_tid, COALESCE(s.tname,c.cteacher) AS lecturer, c.allocation_status "
                + "FROM course c LEFT JOIN department d ON d.dcode=c.dept_code "
                + "LEFT JOIN staff s ON s.tid=c.lecturer_tid "
                + "WHERE c.lecturer_tid IS NOT NULL AND c.lecturer_tid<>''");
        if (hod) {
            sql.append(" AND c.dept_code=?");
        }
        sql.append(" ORDER BY CASE c.allocation_status WHEN 'pending' THEN 0 ELSE 1 END, c.ccode");
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (hod) {
                ps.setString(1, Session.departmentCode);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getString("ccode"), rs.getString("cname"),
                        rs.getString("dept"), rs.getInt("level"),
                        rs.getInt("semester") == 2 ? "2nd" : "1st", rs.getString("lecturer_tid"),
                        rs.getString("lecturer"), rs.getString("allocation_status")});
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load course allocations: " + e.getMessage());
        }
    }

    private void decide(String status) {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String code = String.valueOf(model.getValueAt(row, 0));
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE course SET allocation_status=? WHERE ccode=?")) {
            ps.setString(1, status);
            ps.setString(2, code);
            ps.executeUpdate();
            Audit.log("COURSE_ALLOCATION_" + status.toUpperCase(), "course", code, "HOD decision");
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update allocation: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a course first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }
}
