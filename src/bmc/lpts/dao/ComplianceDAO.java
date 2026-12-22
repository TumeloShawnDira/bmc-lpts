package bmc.lpts.dao;

import bmc.lpts.db.DBConnection;
import bmc.lpts.model.ComplianceCheck;
import bmc.lpts.model.Livestock;
import bmc.lpts.model.User;
import bmc.lpts.model.VetAssignment;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistence for the Compliance module: vet-to-farmer assignments
 * and per-animal compliance checks.
 */
public class ComplianceDAO {

    // ----------------- vet assignments -----------------

    public boolean assignVet(int vetId, int farmerId) {
        String sql = "INSERT IGNORE INTO vet_assignments(vet_id,farmer_id) VALUES(?,?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, vetId);
            ps.setInt(2, farmerId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean removeAssignment(int assignmentId) {
        String sql = "DELETE FROM vet_assignments WHERE assignment_id=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, assignmentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public List<VetAssignment> findAllAssignments() {
        List<VetAssignment> list = new ArrayList<>();
        String sql = "SELECT a.*, v.full_name AS vet_name, f.full_name AS farmer_name "
                   + "FROM vet_assignments a "
                   + "JOIN users v ON a.vet_id=v.user_id "
                   + "JOIN users f ON a.farmer_id=f.user_id "
                   + "ORDER BY a.assigned_at DESC";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                VetAssignment a = new VetAssignment();
                a.setAssignmentId(rs.getInt("assignment_id"));
                a.setVetId(rs.getInt("vet_id"));
                a.setFarmerId(rs.getInt("farmer_id"));
                a.setAssignedAt(rs.getTimestamp("assigned_at"));
                a.setVetName(rs.getString("vet_name"));
                a.setFarmerName(rs.getString("farmer_name"));
                list.add(a);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    /** Farmers currently assigned to the given vet. */
    public List<User> findFarmersForVet(int vetId) {
        List<User> list = new ArrayList<>();
        String sql = "SELECT u.* FROM vet_assignments a "
                   + "JOIN users u ON a.farmer_id=u.user_id "
                   + "WHERE a.vet_id=? ORDER BY u.full_name";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, vetId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    User u = new User();
                    u.setUserId(rs.getInt("user_id"));
                    u.setUsername(rs.getString("username"));
                    u.setFullName(rs.getString("full_name"));
                    u.setRole(rs.getString("role"));
                    u.setPhone(rs.getString("phone"));
                    u.setEmail(rs.getString("email"));
                    list.add(u);
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public List<Livestock> findLivestockForFarmer(int farmerId) {
        return new LivestockDAO().findByFarmer(farmerId);
    }

    // ----------------- compliance checks -----------------

    /** A vet check is valid for this many days from {@code checked_at}. */
    public static final int VALIDITY_DAYS = 90;

    /** Insert or update the compliance check for the animal. UNIQUE(livestock_id)
     *  guarantees one current check per animal; re-recording overwrites it.
     *  Each check is valid for {@link #VALIDITY_DAYS} days. */
    public boolean recordCheck(ComplianceCheck c) {
        String sql = "INSERT INTO compliance_checks("
                + "livestock_id,vet_id,farmer_id,ear_tag_ok,vaccination_ok,age_ok,"
                + "weight_ok,vet_certified,measles_free,status,notes,expires_at) "
                + "VALUES(?,?,?,?,?,?,?,?,?,?,?, DATE_ADD(CURDATE(), INTERVAL " + VALIDITY_DAYS + " DAY)) "
                + "ON DUPLICATE KEY UPDATE "
                + "vet_id=VALUES(vet_id), ear_tag_ok=VALUES(ear_tag_ok), "
                + "vaccination_ok=VALUES(vaccination_ok), age_ok=VALUES(age_ok), "
                + "weight_ok=VALUES(weight_ok), vet_certified=VALUES(vet_certified), "
                + "measles_free=VALUES(measles_free), status=VALUES(status), "
                + "notes=VALUES(notes), checked_at=CURRENT_TIMESTAMP, "
                + "expires_at=DATE_ADD(CURDATE(), INTERVAL " + VALIDITY_DAYS + " DAY)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, c.getLivestockId());
            ps.setInt(2, c.getVetId());
            ps.setInt(3, c.getFarmerId());
            ps.setBoolean(4, c.isEarTagOk());
            ps.setBoolean(5, c.isVaccinationOk());
            ps.setBoolean(6, c.isAgeOk());
            ps.setBoolean(7, c.isWeightOk());
            ps.setBoolean(8, c.isVetCertified());
            ps.setBoolean(9, c.isMeaslesFree());
            ps.setString(10, c.getStatus());
            ps.setString(11, c.getNotes());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    /** Number of compliance checks expiring within the next {@code days} days. */
    public int expiringSoon(int days) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "SELECT COUNT(*) FROM compliance_checks "
              + "WHERE status='COMPLIANT' AND expires_at >= CURDATE() "
              + "AND expires_at <= DATE_ADD(CURDATE(), INTERVAL ? DAY)")) {
            ps.setInt(1, days);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return rs.getInt(1); }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    /** Number of compliance checks already expired. */
    public int alreadyExpired() {
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT COUNT(*) FROM compliance_checks WHERE expires_at < CURDATE()")) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    public boolean deleteCheck(int checkId) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "DELETE FROM compliance_checks WHERE check_id=?")) {
            ps.setInt(1, checkId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public ComplianceCheck findByLivestock(int livestockId) {
        String sql = "SELECT c.*, l.ear_tag, f.full_name AS farmer_name, v.full_name AS vet_name "
                   + "FROM compliance_checks c "
                   + "JOIN livestock l ON c.livestock_id=l.livestock_id "
                   + "JOIN users f ON c.farmer_id=f.user_id "
                   + "JOIN users v ON c.vet_id=v.user_id "
                   + "WHERE c.livestock_id=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, livestockId);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return map(rs); }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<ComplianceCheck> findAllChecks() {
        List<ComplianceCheck> list = new ArrayList<>();
        String sql = "SELECT c.*, l.ear_tag, f.full_name AS farmer_name, v.full_name AS vet_name "
                   + "FROM compliance_checks c "
                   + "JOIN livestock l ON c.livestock_id=l.livestock_id "
                   + "JOIN users f ON c.farmer_id=f.user_id "
                   + "JOIN users v ON c.vet_id=v.user_id "
                   + "ORDER BY c.checked_at DESC";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public List<ComplianceCheck> findChecksByVet(int vetId) {
        List<ComplianceCheck> list = new ArrayList<>();
        String sql = "SELECT c.*, l.ear_tag, f.full_name AS farmer_name, v.full_name AS vet_name "
                   + "FROM compliance_checks c "
                   + "JOIN livestock l ON c.livestock_id=l.livestock_id "
                   + "JOIN users f ON c.farmer_id=f.user_id "
                   + "JOIN users v ON c.vet_id=v.user_id "
                   + "WHERE c.vet_id=? ORDER BY c.checked_at DESC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, vetId);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(map(rs)); }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public List<ComplianceCheck> findChecksByFarmer(int farmerId) {
        List<ComplianceCheck> list = new ArrayList<>();
        String sql = "SELECT c.*, l.ear_tag, f.full_name AS farmer_name, v.full_name AS vet_name "
                   + "FROM compliance_checks c "
                   + "JOIN livestock l ON c.livestock_id=l.livestock_id "
                   + "JOIN users f ON c.farmer_id=f.user_id "
                   + "JOIN users v ON c.vet_id=v.user_id "
                   + "WHERE c.farmer_id=? ORDER BY c.checked_at DESC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, farmerId);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(map(rs)); }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    private ComplianceCheck map(ResultSet rs) throws SQLException {
        ComplianceCheck c = new ComplianceCheck();
        c.setCheckId(rs.getInt("check_id"));
        c.setLivestockId(rs.getInt("livestock_id"));
        c.setVetId(rs.getInt("vet_id"));
        c.setFarmerId(rs.getInt("farmer_id"));
        c.setEarTagOk(rs.getBoolean("ear_tag_ok"));
        c.setVaccinationOk(rs.getBoolean("vaccination_ok"));
        c.setAgeOk(rs.getBoolean("age_ok"));
        c.setWeightOk(rs.getBoolean("weight_ok"));
        c.setVetCertified(rs.getBoolean("vet_certified"));
        c.setMeaslesFree(rs.getBoolean("measles_free"));
        c.setStatus(rs.getString("status"));
        c.setNotes(rs.getString("notes"));
        c.setCheckedAt(rs.getTimestamp("checked_at"));
        try { c.setExpiresAt(rs.getDate("expires_at")); } catch (SQLException ignore) {}
        c.setEarTag(rs.getString("ear_tag"));
        c.setFarmerName(rs.getString("farmer_name"));
        c.setVetName(rs.getString("vet_name"));
        return c;
    }
}
