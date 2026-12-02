package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class AcademicCalendar {

    public static final class SessionItem {

        public final String code;
        public final String startDate;
        public final String endDate;
        public final boolean current;

        public SessionItem(String code, String startDate, String endDate, boolean current) {
            this.code = code;
            this.startDate = startDate;
            this.endDate = endDate;
            this.current = current;
        }

        @Override
        public String toString() {
            return code + (current ? " (current)" : "");
        }
    }

    private AcademicCalendar() {
    }

    public static List<SessionItem> listSessions() {
        List<SessionItem> items = new ArrayList<>();
        String sql = "SELECT code, start_date, end_date, is_current FROM academic_session ORDER BY code DESC";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(new SessionItem(rs.getString("code"), rs.getString("start_date"),
                        rs.getString("end_date"), rs.getInt("is_current") == 1));
            }
        } catch (SQLException e) {
            System.err.println("Could not load academic sessions: " + e.getMessage());
        }
        return items;
    }

    public static List<String> sessionCodes() {
        List<String> codes = new ArrayList<>();
        for (SessionItem item : listSessions()) {
            codes.add(item.code);
        }
        return codes;
    }

    public static String currentSessionCode() {
        String sql = "SELECT code FROM academic_session WHERE is_current=1 ORDER BY code DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getString(1);
            }
        } catch (SQLException e) {
            System.err.println("Could not read current session: " + e.getMessage());
        }
        List<String> codes = sessionCodes();
        return codes.isEmpty() ? null : codes.get(0);
    }

    public static int currentSemester() {
        String sql = "SELECT semester FROM academic_semester WHERE is_current=1 LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("Could not read current semester: " + e.getMessage());
        }
        return 1;
    }

    public static boolean isRegistrationOpen(String sessionCode, int semester) {
        if (sessionCode == null) {
            return false;
        }
        String sql = "SELECT registration_open FROM academic_semester WHERE session_code=? AND semester=?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sessionCode);
            ps.setInt(2, semester);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) == 1;
            }
        } catch (SQLException e) {
            System.err.println("Could not read registration window: " + e.getMessage());
        }
        return false;
    }

    public static void setCurrentSession(String code) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement clear = conn.prepareStatement("UPDATE academic_session SET is_current=0")) {
                clear.executeUpdate();
            }
            try (PreparedStatement set = conn.prepareStatement(
                    "UPDATE academic_session SET is_current=1 WHERE code=?")) {
                set.setString(1, code);
                set.executeUpdate();
            }
            conn.commit();
        }
    }

    public static void setCurrentSemester(String sessionCode, int semester) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement clear = conn.prepareStatement("UPDATE academic_semester SET is_current=0")) {
                clear.executeUpdate();
            }
            try (PreparedStatement set = conn.prepareStatement(
                    "UPDATE academic_semester SET is_current=1 WHERE session_code=? AND semester=?")) {
                set.setString(1, sessionCode);
                set.setInt(2, semester);
                set.executeUpdate();
            }
            try (PreparedStatement session = conn.prepareStatement(
                    "UPDATE academic_session SET is_current=(code=?)")) {
                session.setString(1, sessionCode);
                session.executeUpdate();
            }
            conn.commit();
        }
    }

    public static String semesterLabel(int semester) {
        return semester == 2 ? "2nd Semester" : "1st Semester";
    }

    public static int semesterValue(String label) {
        return label != null && label.toLowerCase().contains("2") ? 2 : 1;
    }

    public static String describeCurrent() {
        String session = currentSessionCode();
        if (session == null) {
            return "No academic session set";
        }
        return session + " - " + semesterLabel(currentSemester());
    }
}
