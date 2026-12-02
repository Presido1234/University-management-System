package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Records important actions for the audit trail (requirement F15). */
public final class Audit {

    private Audit() {
    }

    public static void log(String action, String entity, String entityId, String details) {
        String sql = "INSERT INTO audit_log (actor, role, action, entity, entity_id, details) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, Session.username);
            ps.setString(2, Session.role);
            ps.setString(3, action);
            ps.setString(4, entity);
            ps.setString(5, entityId);
            ps.setString(6, details == null ? null
                    : (details.length() > 500 ? details.substring(0, 500) : details));
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Audit log failed: " + e.getMessage());
        }
    }
}
