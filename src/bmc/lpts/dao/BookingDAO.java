package bmc.lpts.dao;

import bmc.lpts.db.DBConnection;
import bmc.lpts.model.Booking;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BookingDAO {

    public boolean add(Booking b) {
        String sql = "INSERT INTO bookings(farmer_id,booking_date,slaughter_date,cattle_count,hub,status,notes) VALUES(?,?,?,?,?,?,?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, b.getFarmerId());
            ps.setDate(2, b.getBookingDate());
            ps.setDate(3, b.getSlaughterDate());
            ps.setInt(4, b.getCattleCount());
            ps.setString(5, b.getHub());
            ps.setString(6, b.getStatus() == null ? "PENDING" : b.getStatus());
            ps.setString(7, b.getNotes());
            int n = ps.executeUpdate();
            if (n > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) b.setBookingId(keys.getInt(1));
                }
                // any livestock already linked to this booking moves to BOOKED
                new LivestockDAO().markLinkedAsBooked(b.getBookingId());
                return true;
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public boolean updateStatus(int bookingId, String status) {
        String sql = "UPDATE bookings SET status=? WHERE booking_id=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, bookingId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean delete(int bookingId) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "DELETE FROM bookings WHERE booking_id=?")) {
            ps.setInt(1, bookingId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public List<Booking> findAll() {
        return list("SELECT b.*, u.full_name FROM bookings b JOIN users u ON b.farmer_id=u.user_id ORDER BY b.booking_date DESC", -1);
    }

    public List<Booking> findByFarmer(int farmerId) {
        return list("SELECT b.*, u.full_name FROM bookings b JOIN users u ON b.farmer_id=u.user_id WHERE b.farmer_id=? ORDER BY b.booking_date DESC", farmerId);
    }

    public Booking findById(int bookingId) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "SELECT b.*, u.full_name FROM bookings b JOIN users u ON b.farmer_id=u.user_id WHERE b.booking_id=?")) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return mapRow(rs); }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    /** Daily capacity for the hub, defaulting to 0 if no row. */
    public int dailyCapacity(String hub) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "SELECT daily_capacity FROM hub_capacity WHERE hub=?")) {
            ps.setString(1, hub);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return rs.getInt(1); }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    /** Booked + confirmed cattle on (hub, date), excluding cancelled. */
    public int bookedOnDay(String hub, java.sql.Date day) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "SELECT COALESCE(SUM(cattle_count),0) FROM bookings "
              + "WHERE hub=? AND slaughter_date=? AND status<>'CANCELLED'")) {
            ps.setString(1, hub);
            ps.setDate(2, day);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return rs.getInt(1); }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    /** Remaining slots = capacity - already booked. */
    public int remainingSlots(String hub, java.sql.Date day) {
        return Math.max(0, dailyCapacity(hub) - bookedOnDay(hub, day));
    }

    /** Number of livestock the farmer has linked to this booking. */
    public int linkedAnimalCount(int bookingId) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "SELECT COUNT(*) FROM livestock WHERE booking_id=?")) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return rs.getInt(1); }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    private List<Booking> list(String sql, int filter) {
        List<Booking> out = new ArrayList<>();
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            if (filter >= 0) ps.setInt(1, filter);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) out.add(mapRow(rs)); }
        } catch (SQLException e) { e.printStackTrace(); }
        return out;
    }

    private Booking mapRow(ResultSet rs) throws SQLException {
        Booking b = new Booking();
        b.setBookingId(rs.getInt("booking_id"));
        b.setFarmerId(rs.getInt("farmer_id"));
        b.setBookingDate(rs.getDate("booking_date"));
        b.setSlaughterDate(rs.getDate("slaughter_date"));
        b.setCattleCount(rs.getInt("cattle_count"));
        b.setHub(rs.getString("hub"));
        b.setStatus(rs.getString("status"));
        b.setNotes(rs.getString("notes"));
        try { b.setFarmerName(rs.getString("full_name")); } catch (SQLException ignore) {}
        return b;
    }
}
