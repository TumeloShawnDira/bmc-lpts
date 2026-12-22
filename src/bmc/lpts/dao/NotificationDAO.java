package bmc.lpts.dao;

import bmc.lpts.db.DBConnection;
import bmc.lpts.model.Notification;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {

    public boolean save(Notification n) {
        String sql = "INSERT INTO notifications(user_id,channel,recipient,subject,message,status) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, n.getUserId());
            ps.setString(2, n.getChannel());
            ps.setString(3, n.getRecipient());
            ps.setString(4, n.getSubject());
            ps.setString(5, n.getMessage());
            ps.setString(6, n.getStatus() == null ? "SENT" : n.getStatus());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public List<Notification> findAll() {
        List<Notification> list = new ArrayList<>();
        String sql = "SELECT n.*, u.full_name FROM notifications n JOIN users u ON n.user_id=u.user_id ORDER BY n.created_at DESC";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public List<Notification> findForUser(int userId) {
        List<Notification> list = new ArrayList<>();
        String sql = "SELECT n.*, u.full_name FROM notifications n JOIN users u ON n.user_id=u.user_id WHERE n.user_id=? ORDER BY n.created_at DESC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    private Notification map(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.setNotificationId(rs.getInt("notification_id"));
        n.setUserId(rs.getInt("user_id"));
        n.setChannel(rs.getString("channel"));
        n.setRecipient(rs.getString("recipient"));
        n.setSubject(rs.getString("subject"));
        n.setMessage(rs.getString("message"));
        n.setStatus(rs.getString("status"));
        n.setCreatedAt(rs.getTimestamp("created_at"));
        try { n.setUserName(rs.getString("full_name")); } catch (SQLException ignore) {}
        return n;
    }
}
