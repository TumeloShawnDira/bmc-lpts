package bmc.lpts.dao;

import bmc.lpts.db.DBConnection;
import bmc.lpts.model.Payment;
import bmc.lpts.model.User;
import bmc.lpts.service.PricingService;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistence + business logic for the BMC payment workflow.
 *
 * Targeted business problems:
 *   - "Payment delays of up to two weeks": payments are written same-day
 *     with batch_ref + bank_reference + paid_at populated, ready for an
 *     EFT bank-file export.
 *   - "Limited traceability": writes an audit_log row for every payment
 *     and refuses payment if the vet compliance check has expired.
 *   - "Data silos": exposes SLA stats (avg / max days to pay, overdue
 *     count) consumed by the Operations Dashboard.
 */
public class PaymentDAO {

    /** BMC service-level commitment: payment within this many days of slaughter. */
    public static final int PAYMENT_SLA_DAYS = 2;

    public static class Result {
        public final boolean success;
        public final String  errorMessage;
        public final Payment payment;
        public Result(boolean s, String e, Payment p) { success = s; errorMessage = e; payment = p; }
    }

    /**
     * Slaughter -> compute payment -> insert payment, with a number of
     * pre-conditions enforced for BMC operational safety:
     *
     *   1. The selected animal must have a current (non-expired) COMPLIANT
     *      compliance check on file. No compliance, no payment.
     *   2. An animal can only be slaughtered + paid once. The DB
     *      enforces this via UNIQUE(livestock_id) on slaughter_records
     *      and UNIQUE(record_id) on payments.
     *   3. The animal life-cycle must reach SLAUGHTERED before PAID.
     */
    public Result processSlaughterAndPayment(int bookingId, int livestockId,
                                             double carcassWeight, String grade,
                                             boolean measlesAffected, boolean applyIncentive,
                                             int farmerId, User actor) {
        Connection c = DBConnection.getConnection();
        try {
            // pre-check 1: compliance is on file, not expired, not failed
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT status, expires_at FROM compliance_checks WHERE livestock_id=?")) {
                ps.setInt(1, livestockId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next())
                        return new Result(false, "This animal has no compliance check on file. "
                                + "Ask the assigned vet to record one before processing payment.", null);
                    if (!"COMPLIANT".equals(rs.getString("status")))
                        return new Result(false, "This animal failed the vet compliance check; payment is blocked.", null);
                    java.sql.Date expires = rs.getDate("expires_at");
                    if (expires != null && expires.toLocalDate().isBefore(java.time.LocalDate.now()))
                        return new Result(false, "The vet compliance check for this animal has EXPIRED on "
                                + expires + ". Ask the assigned vet to re-certify before paying.", null);
                }
            }
            // pre-check 2: not already slaughtered/paid
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT 1 FROM slaughter_records WHERE livestock_id=?")) {
                ps.setInt(1, livestockId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next())
                        return new Result(false, "This animal has already been slaughtered and paid for.", null);
                }
            }

            c.setAutoCommit(false);
            int recordId;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO slaughter_records(booking_id,livestock_id,carcass_weight,grade,"
                  + "measles_affected,incentive_applied,slaughter_date) VALUES(?,?,?,?,?,?,CURDATE())",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, bookingId);
                ps.setInt(2, livestockId);
                ps.setDouble(3, carcassWeight);
                ps.setString(4, grade);
                ps.setBoolean(5, measlesAffected);
                ps.setBoolean(6, applyIncentive);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) { keys.next(); recordId = keys.getInt(1); }
            }

            double gross;
            try (CallableStatement cs = c.prepareCall("{call sp_compute_payment(?, ?)}")) {
                cs.setInt(1, recordId);
                cs.registerOutParameter(2, Types.DECIMAL);
                cs.execute();
                gross = cs.getDouble(2);
            }

            double rate  = PricingService.basePricePerKg(grade, carcassWeight);
            double bonus = PricingService.incentiveBonusPerKg(grade, carcassWeight, applyIncentive)
                         - (measlesAffected ? PricingService.MEASLES_PENALTY_PER_KG : 0.0);

            // statutory deductions => payslip
            PricingService.Deductions ded = PricingService.computeDeductions(gross);

            // EFT batch + bank reference (would be picked up by the bank file export job)
            long now = System.currentTimeMillis();
            String batchRef = "BMC-EFT-" + java.time.LocalDate.now().toString().replace("-", "");
            String bankRef  = "BMC-PAY-" + now;
            String ref      = "BMC-" + now;

            int paymentId;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO payments(record_id,farmer_id,amount,rate_per_kg,grade_bonus,"
                  + "gross_amount,withholding_tax,bmc_levy,net_amount,"
                  + "batch_ref,bank_reference,paid_at,status,reference) "
                  + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, recordId);
                ps.setInt(2, farmerId);
                ps.setDouble(3, ded.gross);
                ps.setDouble(4, rate);
                ps.setDouble(5, bonus);
                ps.setDouble(6, ded.gross);
                ps.setDouble(7, ded.withholdingTax);
                ps.setDouble(8, ded.bmcLevy);
                ps.setDouble(9, ded.net);
                ps.setString(10, batchRef);
                ps.setString(11, bankRef);
                ps.setTimestamp(12, new Timestamp(now));
                ps.setString(13, "PAID");
                ps.setString(14, ref);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) { keys.next(); paymentId = keys.getInt(1); }
            }

            c.commit();

            // Move livestock through the rest of its life-cycle: SLAUGHTERED -> PAID
            LivestockDAO ldao = new LivestockDAO();
            ldao.transitionStatus(livestockId, "SLAUGHTERED");
            ldao.transitionStatus(livestockId, "PAID");

            // Audit
            new AuditDAO().log(actor, "PAYMENT_PROCESSED", "PAYMENT", String.valueOf(paymentId),
                    "animal=" + livestockId + " grade=" + grade
                    + " gross=" + ded.gross + " net=" + ded.net
                    + " batch=" + batchRef);

            Payment p = new Payment();
            p.setPaymentId(paymentId);
            p.setRecordId(recordId);
            p.setFarmerId(farmerId);
            p.setAmount(ded.gross);
            p.setRatePerKg(rate);
            p.setGradeBonus(bonus);
            p.setGrossAmount(ded.gross);
            p.setWithholdingTax(ded.withholdingTax);
            p.setBmcLevy(ded.bmcLevy);
            p.setNetAmount(ded.net);
            p.setBatchRef(batchRef);
            p.setBankReference(bankRef);
            p.setPaidAt(new Timestamp(now));
            p.setStatus("PAID");
            p.setReference(ref);
            return new Result(true, null, p);
        } catch (SQLException e) {
            try { c.rollback(); } catch (SQLException ignore) {}
            return new Result(false, "Database error: " + e.getMessage(), null);
        } finally {
            try { c.setAutoCommit(true); } catch (SQLException ignore) {}
        }
    }

    public List<Payment> findAll() { return list(null, -1); }

    public List<Payment> findByFarmer(int farmerId) { return list(" WHERE p.farmer_id=?", farmerId); }

    /** For the legacy graphics demo: count slaughter records for the current month. */
    public int totalSlaughterThisMonth() {
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT COUNT(*) FROM slaughter_records "
                   + "WHERE YEAR(slaughter_date)=YEAR(CURDATE()) "
                   + "AND MONTH(slaughter_date)=MONTH(CURDATE())")) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    /** For the legacy graphics demo: total amount paid in the current month. */
    public double totalPaidThisMonth() {
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT COALESCE(SUM(amount),0) FROM payments "
                   + "WHERE YEAR(payment_date)=YEAR(CURDATE()) "
                   + "AND MONTH(payment_date)=MONTH(CURDATE()) "
                   + "AND status='PAID'")) {
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 0.0;
    }

    // ---------------- SLA / dashboard analytics ----------------

    /** Holder for cross-departmental payment-SLA statistics. */
    public static final class SlaStats {
        public final double avgDaysToPay;
        public final int    maxDaysToPay;
        public final int    overdueCount;     // slaughtered but not paid past the SLA
        public final int    paidThisMonth;
        public final double bwpThisMonth;
        public SlaStats(double avg, int max, int overdue, int paidThisMonth, double bwpThisMonth) {
            this.avgDaysToPay = avg; this.maxDaysToPay = max;
            this.overdueCount = overdue;
            this.paidThisMonth = paidThisMonth; this.bwpThisMonth = bwpThisMonth;
        }
    }

    public SlaStats slaStats() {
        double avg = 0; int max = 0;
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT AVG(DATEDIFF(p.paid_at, s.slaughter_date)) AS avg_days, "
                   + "       MAX(DATEDIFF(p.paid_at, s.slaughter_date)) AS max_days "
                   + "FROM payments p JOIN slaughter_records s ON p.record_id=s.record_id "
                   + "WHERE p.paid_at IS NOT NULL")) {
            if (rs.next()) { avg = rs.getDouble("avg_days"); max = rs.getInt("max_days"); }
        } catch (SQLException e) { e.printStackTrace(); }

        int overdue = 0;
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "SELECT COUNT(*) FROM slaughter_records s "
              + "LEFT JOIN payments p ON p.record_id=s.record_id "
              + "WHERE p.payment_id IS NULL "
              + "AND DATEDIFF(CURDATE(), s.slaughter_date) > ?")) {
            ps.setInt(1, PAYMENT_SLA_DAYS);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) overdue = rs.getInt(1); }
        } catch (SQLException e) { e.printStackTrace(); }

        int paidM = 0; double bwpM = 0.0;
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT COUNT(*), COALESCE(SUM(amount),0) FROM payments "
                   + "WHERE YEAR(payment_date)=YEAR(CURDATE()) "
                   + "AND MONTH(payment_date)=MONTH(CURDATE()) "
                   + "AND status='PAID'")) {
            if (rs.next()) { paidM = rs.getInt(1); bwpM = rs.getDouble(2); }
        } catch (SQLException e) { e.printStackTrace(); }

        return new SlaStats(avg, max, overdue, paidM, bwpM);
    }

    private List<Payment> list(String where, int farmerId) {
        List<Payment> out = new ArrayList<>();
        String sql = "SELECT p.*, u.full_name FROM payments p JOIN users u ON p.farmer_id=u.user_id"
                   + (where == null ? "" : where) + " ORDER BY p.payment_date DESC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            if (where != null) ps.setInt(1, farmerId);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) out.add(map(rs)); }
        } catch (SQLException e) { e.printStackTrace(); }
        return out;
    }

    private Payment map(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setPaymentId(rs.getInt("payment_id"));
        p.setRecordId(rs.getInt("record_id"));
        p.setFarmerId(rs.getInt("farmer_id"));
        p.setAmount(rs.getDouble("amount"));
        p.setRatePerKg(rs.getDouble("rate_per_kg"));
        p.setGradeBonus(rs.getDouble("grade_bonus"));
        p.setPaymentDate(rs.getTimestamp("payment_date"));
        p.setStatus(rs.getString("status"));
        p.setReference(rs.getString("reference"));
        try { p.setGrossAmount(rs.getDouble("gross_amount")); } catch (SQLException ignore) {}
        try { p.setWithholdingTax(rs.getDouble("withholding_tax")); } catch (SQLException ignore) {}
        try { p.setBmcLevy(rs.getDouble("bmc_levy")); } catch (SQLException ignore) {}
        try { p.setNetAmount(rs.getDouble("net_amount")); } catch (SQLException ignore) {}
        try { p.setBatchRef(rs.getString("batch_ref")); } catch (SQLException ignore) {}
        try { p.setBankReference(rs.getString("bank_reference")); } catch (SQLException ignore) {}
        try { p.setPaidAt(rs.getTimestamp("paid_at")); } catch (SQLException ignore) {}
        try { p.setFarmerName(rs.getString("full_name")); } catch (SQLException ignore) {}
        return p;
    }
}
