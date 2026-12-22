package bmc.lpts.dao;

import bmc.lpts.db.DBConnection;
import bmc.lpts.model.AuditLog;
import bmc.lpts.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistence for the AUDIT LOG.
 *
 * Every write that matters (livestock add/delete, weight change,
 * compliance save/delete, payment processed) calls
 * {@link #log(User,String,String,String,String)}. The log lets
 * BMC answer the "who did what, when?" question that paper records
 * can't, and is the single biggest data-integrity win in this round.
 */
public class AuditDAO {

    /** Convenience: write one audit row. Errors are swallowed because
     *  audit failures must never break the parent business operation. */
    public void log(User actor, String action, String entity, String entityId, String details) {
        String sql = "INSERT INTO audit_log(user_id,username,action,entity,entity_id,details) "
                   + "VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            if (actor == null) {
                ps.setNull(1, Types.INTEGER);
                ps.setString(2, "system");
            } else {
                ps.setInt(1, actor.getUserId());
                ps.setString(2, actor.getUsername());
            }
            ps.setString(3, action);
            ps.setString(4, entity);
            ps.setString(5, entityId);
            ps.setString(6, details);
            ps.executeUpdate();
        } catch (SQLException e) {
            // never fail the calling business action because of audit
            System.err.println("audit log failed: " + e.getMessage());
        }
    }

    public List<AuditLog> findRecent(int limit) {
        List<AuditLog> out = new ArrayList<>();
        String sql = "SELECT * FROM audit_log ORDER BY created_at DESC, audit_id DESC LIMIT ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(map(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return out;
    }

    public List<AuditLog> findByEntity(String entity, String entityId) {
        List<AuditLog> out = new ArrayList<>();
        String sql = "SELECT * FROM audit_log WHERE entity=? AND entity_id=? ORDER BY created_at DESC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, entity);
            ps.setString(2, entityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(map(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return out;
    }

    private AuditLog map(ResultSet rs) throws SQLException {
        AuditLog a = new AuditLog();
        a.setAuditId(rs.getLong("audit_id"));
        int uid = rs.getInt("user_id");
        a.setUserId(rs.wasNull() ? null : uid);
        a.setUsername(rs.getString("username"));
        a.setAction(rs.getString("action"));
        a.setEntity(rs.getString("entity"));
        a.setEntityId(rs.getString("entity_id"));
        a.setDetails(rs.getString("details"));
        a.setCreatedAt(rs.getTimestamp("created_at"));
        return a;
    }
}
