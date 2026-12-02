package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class Registrations {

    public static final int MAX_UNITS = 30;

    public static final class CourseOption {

        public final String code;
        public final String name;
        public final int units;
        public final int level;

        public CourseOption(String code, String name, int units, int level) {
            this.code = code;
            this.name = name;
            this.units = units;
            this.level = level;
        }

        @Override
        public String toString() {
            return code + " - " + name + " (" + units + " unit" + (units == 1 ? "" : "s") + ")";
        }
    }

    private Registrations() {
    }

    public static String[] studentInfo(String sid) {
        String sql = "SELECT s.level, s.dept_code, COALESCE(d.dname, s.dept) AS dname "
                + "FROM stureg s LEFT JOIN department d ON d.dcode = s.dept_code WHERE s.sid = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new String[]{String.valueOf(rs.getInt("level")),
                        rs.getString("dept_code"), rs.getString("dname")};
                }
            }
        } catch (SQLException e) {
            System.err.println("Could not load student: " + e.getMessage());
        }
        return null;
    }

    public static List<CourseOption> availableCourses(String sid, String sessionCode, int semester) {
        List<CourseOption> options = new ArrayList<>();
        String[] info = studentInfo(sid);
        if (info == null) {
            return options;
        }
        int level;
        try {
            level = Integer.parseInt(info[0]);
        } catch (NumberFormatException ex) {
            level = 100;
        }
        String deptCode = info[1];
        boolean hasDept = deptCode != null && !deptCode.trim().isEmpty();

        String sql = "SELECT c.ccode, c.cname, c.units, c.level FROM course c "
                + "WHERE c.level = ? "
                + (hasDept ? "AND (c.dept_code = ? OR c.dept_code = 'GNS') " : "")
                + "AND c.semester = ? "
                + "AND NOT EXISTS (SELECT 1 FROM course_registration r WHERE r.sid = ? "
                + "AND r.ccode = c.ccode AND r.session_code = ? AND r.semester = ?) "
                + "ORDER BY c.ccode";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            int index = 1;
            ps.setInt(index++, level);
            if (hasDept) {
                ps.setString(index++, deptCode);
            }
            ps.setInt(index++, semester);
            ps.setString(index++, sid);
            ps.setString(index++, sessionCode);
            ps.setInt(index, semester);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    options.add(new CourseOption(rs.getString("ccode"), rs.getString("cname"),
                            rs.getInt("units"), rs.getInt("level")));
                }
            }
        } catch (SQLException e) {
            System.err.println("Could not load available courses: " + e.getMessage());
        }
        return options;
    }

    public static int totalUnits(String sid, String sessionCode, int semester) {
        String sql = "SELECT COALESCE(SUM(units), 0) FROM course_registration "
                + "WHERE sid = ? AND session_code = ? AND semester = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sid);
            ps.setString(2, sessionCode);
            ps.setInt(3, semester);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("Could not total units: " + e.getMessage());
        }
        return 0;
    }

    public static void register(String sid, String sessionCode, int semester, List<CourseOption> courses,
            String status) throws SQLException {
        String sql = "INSERT IGNORE INTO course_registration "
                + "(sid, ccode, session_code, semester, level, units, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            for (CourseOption course : courses) {
                ps.setString(1, sid);
                ps.setString(2, course.code);
                ps.setString(3, sessionCode);
                ps.setInt(4, semester);
                ps.setInt(5, course.level);
                ps.setInt(6, course.units);
                ps.setString(7, status);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
