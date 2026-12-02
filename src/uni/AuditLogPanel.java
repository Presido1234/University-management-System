package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Administrator view of the audit trail (requirement F15). */
public class AuditLogPanel extends ModulePanel {

    private static final String[] COLUMNS = {"ID", "Actor", "Role", "Action", "Entity",
        "Entity ID", "Details", "Time"};

    public AuditLogPanel() {
        super("Audit Log", "A record of important actions such as score changes, approvals and payments.",
                COLUMNS, "audit_log");
        refresh();
    }

    @Override
    protected void load() {
        String sql = "SELECT id, actor, role, action, entity, entity_id, details, created_at "
                + "FROM audit_log ORDER BY id DESC LIMIT 2000";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{rs.getInt("id"), nullToDash(rs.getString("actor")),
                    nullToDash(rs.getString("role")), rs.getString("action"),
                    nullToDash(rs.getString("entity")), nullToDash(rs.getString("entity_id")),
                    nullToDash(rs.getString("details")), rs.getString("created_at")});
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load audit log: " + e.getMessage());
        }
    }

    private static String nullToDash(String value) {
        return value == null || value.trim().isEmpty() ? "-" : value;
    }
}
