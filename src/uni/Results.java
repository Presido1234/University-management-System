package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class Results {

    public static final double CA_MAX = 30.0;
    public static final double EXAM_MAX = 70.0;

    private Results() {
    }

    public static String grade(double total) {
        if (total >= 70) {
            return "A";
        }
        if (total >= 60) {
            return "B";
        }
        if (total >= 50) {
            return "C";
        }
        if (total >= 45) {
            return "D";
        }
        if (total >= 40) {
            return "E";
        }
        return "F";
    }

    public static double gradePoint(double total) {
        if (total >= 70) {
            return 5.0;
        }
        if (total >= 60) {
            return 4.0;
        }
        if (total >= 50) {
            return 3.0;
        }
        if (total >= 45) {
            return 2.0;
        }
        if (total >= 40) {
            return 1.0;
        }
        return 0.0;
    }

    public static double semesterGpa(String sid, String sessionCode, int semester) {
        String sql = "SELECT ROUND(SUM(grade_point * units) / NULLIF(SUM(units), 0), 2) AS gpa "
                + "FROM result WHERE sid = ? AND session_code = ? AND semester = ? "
                + "AND status = 'published'";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sid);
            ps.setString(2, sessionCode);
            ps.setInt(3, semester);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("gpa");
                }
            }
        } catch (SQLException e) {
            System.err.println("Could not compute semester GPA: " + e.getMessage());
        }
        return 0.0;
    }

    public static double cgpa(String sid) {
        String sql = "SELECT ROUND(SUM(grade_point * units) / NULLIF(SUM(units), 0), 2) AS cgpa "
                + "FROM result WHERE sid = ? AND status = 'published'";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("cgpa");
                }
            }
        } catch (SQLException e) {
            System.err.println("Could not compute CGPA: " + e.getMessage());
        }
        return 0.0;
    }

    /**
     * Recomputes total, grade and grade points for results in the given scope
     * (all results when sessionCode is null), then refreshes every student's
     * CGPA on the stureg table.
     */
    public static void recomputeAll(String sessionCode, Integer semester) throws SQLException {
        List<Object[]> rows = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT id, ca_score, exam_score FROM result WHERE 1=1");
        if (sessionCode != null) {
            sql.append(" AND session_code = ?");
        }
        if (semester != null) {
            sql.append(" AND semester = ?");
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int index = 1;
            if (sessionCode != null) {
                ps.setString(index++, sessionCode);
            }
            if (semester != null) {
                ps.setInt(index, semester);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[]{rs.getInt("id"), rs.getDouble("ca_score"), rs.getDouble("exam_score")});
                }
            }
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE result SET total=?, grade=?, grade_point=? WHERE id=?")) {
                for (Object[] row : rows) {
                    double total = (Double) row[1] + (Double) row[2];
                    ps.setDouble(1, total);
                    ps.setString(2, grade(total));
                    ps.setDouble(3, gradePoint(total));
                    ps.setInt(4, (Integer) row[0]);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE stureg s SET cgpa = COALESCE((SELECT ROUND("
                    + "SUM(r.grade_point * r.units) / NULLIF(SUM(r.units), 0), 2) "
                    + "FROM result r WHERE r.sid = s.sid AND r.status='published'), 0.00)")) {
                ps.executeUpdate();
            }
            conn.commit();
        }
    }
}
