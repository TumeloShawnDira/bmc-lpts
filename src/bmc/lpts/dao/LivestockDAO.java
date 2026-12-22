package bmc.lpts.dao;

import bmc.lpts.db.DBConnection;
import bmc.lpts.model.Livestock;
import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Persistence + life-cycle for livestock.
 *
 *   - Ear-tag must match the BMC Botswana national livestock format
 *     ^BW-[A-Z]{3}-\d{4}$  (e.g. BW-LOB-0001).
 *   - status follows the life-cycle:
 *         REGISTERED -> BOOKED -> DELIVERED -> SLAUGHTERED -> PAID
 *     and {@link #transitionStatus(int,String)} refuses illegal jumps.
 *     This is what guarantees an animal cannot be slaughtered before
 *     it was booked, or paid before it was slaughtered.
 */
public class LivestockDAO {

    /** BMC Botswana national livestock identification: BW-XXX-#### */
    public static final Pattern EAR_TAG_PATTERN = Pattern.compile("^BW-[A-Z]{3}-\\d{4}$");

    public static boolean isValidEarTagFormat(String tag) {
        return tag != null && EAR_TAG_PATTERN.matcher(tag).matches();
    }

    /** Allowed transitions out of each status (life-cycle state machine). */
    private static final java.util.Map<String, java.util.Set<String>> NEXT_STATES =
            new java.util.HashMap<>();
    static {
        NEXT_STATES.put("REGISTERED",  set("BOOKED", "CONDEMNED"));
        NEXT_STATES.put("BOOKED",      set("DELIVERED", "REGISTERED", "CONDEMNED"));
        NEXT_STATES.put("DELIVERED",   set("SLAUGHTERED", "CONDEMNED"));
        NEXT_STATES.put("SLAUGHTERED", set("PAID", "CONDEMNED"));
        NEXT_STATES.put("PAID",        set());                 // terminal
        NEXT_STATES.put("CONDEMNED",   set());                 // terminal
    }
    private static java.util.Set<String> set(String... s) {
        return new java.util.HashSet<>(Arrays.asList(s));
    }

    public boolean add(Livestock l) throws SQLException {
        if (!isValidEarTagFormat(l.getEarTag())) {
            throw new SQLException("Invalid ear-tag format. Required: BW-XXX-#### (e.g. BW-LOB-0001)");
        }
        String sql = "INSERT INTO livestock(ear_tag,farmer_id,breed,age_months,weight_kg,"
                   + "farm_origin,vaccination,producer_brand,zonal_brand,vet_certified,booking_id,status) "
                   + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, l.getEarTag());
            ps.setInt(2, l.getFarmerId());
            ps.setString(3, l.getBreed());
            ps.setInt(4, l.getAgeMonths());
            ps.setDouble(5, l.getWeightKg());
            ps.setString(6, l.getFarmOrigin());
            ps.setString(7, l.getVaccination());
            ps.setString(8, l.getProducerBrand());
            ps.setString(9, l.getZonalBrand());
            ps.setBoolean(10, l.isVetCertified());
            if (l.getBookingId() == null) ps.setNull(11, Types.INTEGER);
            else ps.setInt(11, l.getBookingId());
            // animals attached to a booking start at BOOKED, otherwise REGISTERED
            ps.setString(12, l.getBookingId() == null ? "REGISTERED" : "BOOKED");
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateWeight(int livestockId, double weightKg) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "UPDATE livestock SET weight_kg=? WHERE livestock_id=?")) {
            ps.setDouble(1, weightKg);
            ps.setInt(2, livestockId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    /** Move an animal to a new life-cycle state. Refuses illegal jumps. */
    public boolean transitionStatus(int livestockId, String newStatus) {
        String current = currentStatus(livestockId);
        if (current == null) return false;
        java.util.Set<String> allowed = NEXT_STATES.getOrDefault(current, java.util.Collections.emptySet());
        if (!allowed.contains(newStatus)) {
            System.err.println("Refused illegal status transition for animal "
                    + livestockId + ": " + current + " -> " + newStatus);
            return false;
        }
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "UPDATE livestock SET status=? WHERE livestock_id=?")) {
            ps.setString(1, newStatus);
            ps.setInt(2, livestockId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public String currentStatus(int livestockId) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "SELECT status FROM livestock WHERE livestock_id=?")) {
            ps.setInt(1, livestockId);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return rs.getString(1); }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    /** Transition every animal currently linked to the booking to BOOKED.
     *  Used by BookingDAO when a new booking row is created. */
    public int markLinkedAsBooked(int bookingId) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "UPDATE livestock SET status='BOOKED' WHERE booking_id=? AND status='REGISTERED'")) {
            ps.setInt(1, bookingId);
            return ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); return 0; }
    }

    public boolean delete(int livestockId) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "DELETE FROM livestock WHERE livestock_id=?")) {
            ps.setInt(1, livestockId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean earTagExists(String earTag) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "SELECT 1 FROM livestock WHERE ear_tag=?")) {
            ps.setString(1, earTag);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public List<Livestock> findByFarmer(int farmerId) {
        return list("WHERE l.farmer_id=? ORDER BY l.ear_tag", farmerId);
    }

    public List<Livestock> findByBooking(int bookingId) {
        return list("WHERE l.booking_id=? ORDER BY l.ear_tag", bookingId);
    }

    public List<Livestock> findAll() {
        return listAll("ORDER BY l.ear_tag");
    }

    /** Livestock belonging to any farmer assigned to the given vet,
     *  with their current compliance status joined in. */
    public List<Livestock> findForVet(int vetId) {
        List<Livestock> out = new ArrayList<>();
        String sql = baseSelect()
                + "JOIN vet_assignments a ON a.farmer_id=l.farmer_id "
                + "WHERE a.vet_id=? ORDER BY u.full_name, l.ear_tag";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, vetId);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) out.add(map(rs)); }
        } catch (SQLException e) { e.printStackTrace(); }
        return out;
    }

    public Livestock findById(int livestockId) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                baseSelect() + "WHERE l.livestock_id=?")) {
            ps.setInt(1, livestockId);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return map(rs); }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    private List<Livestock> list(String whereOrderBy, int id) {
        List<Livestock> out = new ArrayList<>();
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                baseSelect() + whereOrderBy)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) out.add(map(rs)); }
        } catch (SQLException e) { e.printStackTrace(); }
        return out;
    }

    private List<Livestock> listAll(String orderBy) {
        List<Livestock> out = new ArrayList<>();
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(baseSelect() + orderBy)) {
            while (rs.next()) out.add(map(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return out;
    }

    /** Base SELECT joining farmer name + latest compliance status for the animal. */
    private String baseSelect() {
        return "SELECT l.*, u.full_name AS farmer_name, c.status AS compliance_status "
             + "FROM livestock l "
             + "JOIN users u ON l.farmer_id=u.user_id "
             + "LEFT JOIN compliance_checks c ON c.livestock_id=l.livestock_id ";
    }

    private Livestock map(ResultSet rs) throws SQLException {
        Livestock l = new Livestock();
        l.setLivestockId(rs.getInt("livestock_id"));
        l.setEarTag(rs.getString("ear_tag"));
        l.setFarmerId(rs.getInt("farmer_id"));
        l.setBreed(rs.getString("breed"));
        l.setAgeMonths(rs.getInt("age_months"));
        l.setWeightKg(rs.getDouble("weight_kg"));
        l.setFarmOrigin(rs.getString("farm_origin"));
        l.setVaccination(rs.getString("vaccination"));
        try { l.setProducerBrand(rs.getString("producer_brand")); } catch (SQLException ignore) {}
        try { l.setZonalBrand(rs.getString("zonal_brand")); } catch (SQLException ignore) {}
        l.setVetCertified(rs.getBoolean("vet_certified"));
        try {
            int b = rs.getInt("booking_id");
            if (!rs.wasNull()) l.setBookingId(b);
        } catch (SQLException ignore) {}
        try { l.setLifecycleStatus(rs.getString("status")); } catch (SQLException ignore) {}
        try { l.setFarmerName(rs.getString("farmer_name")); } catch (SQLException ignore) {}
        try {
            String s = rs.getString("compliance_status");
            l.setComplianceStatus(s == null ? "NOT_CHECKED" : s);
        } catch (SQLException ignore) { l.setComplianceStatus("NOT_CHECKED"); }
        return l;
    }
}
