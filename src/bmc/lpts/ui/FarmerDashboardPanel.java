package bmc.lpts.ui;

import bmc.lpts.db.DBConnection;
import bmc.lpts.model.Booking;
import bmc.lpts.model.Livestock;
import bmc.lpts.model.Payment;
import bmc.lpts.model.User;
import bmc.lpts.dao.BookingDAO;
import bmc.lpts.dao.LivestockDAO;
import bmc.lpts.dao.PaymentDAO;

import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Farmer-facing analytical dashboard.
 *
 * Mirrors the staff Operations Dashboard but only with KPIs that are
 * meaningful to ONE farmer's own herd, bookings and payments:
 *
 *   - My livestock (registered / booked / slaughtered / paid)
 *   - My bookings  (pending / confirmed / cancelled)
 *   - My earnings  (BWP this month, total ever, last payment)
 *   - My compliance (animals with expired or missing vet check)
 *   - Average days BMC took to pay me
 *   - A tiny bar-chart of my last six payments (BWP, net)
 */
public class FarmerDashboardPanel extends JPanel {

    private static final Color BMC_NAVY  = new Color(33, 64, 95);
    private static final Color BMC_GOLD  = new Color(196, 154, 60);
    private static final Color BMC_LIGHT = new Color(245, 247, 250);
    private static final Color OK_GREEN  = new Color(60, 130, 80);
    private static final Color WARN_RED  = new Color(180, 50, 50);

    private final User farmer;
    private final JPanel grid  = new JPanel(new GridLayout(0, 4, 14, 14));
    private final BarChart chart = new BarChart();

    public FarmerDashboardPanel(User farmer) {
        this.farmer = farmer;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        setBackground(Color.WHITE);

        JLabel title = new JLabel("My Dashboard  -  " + farmer.getFullName());
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(BMC_NAVY);
        add(title, BorderLayout.NORTH);

        grid.setOpaque(false);

        JPanel chartWrap = new JPanel(new BorderLayout(0, 6));
        chartWrap.setOpaque(false);
        chartWrap.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        JLabel chartTitle = new JLabel("Last 6 payments  (BWP net)");
        chartTitle.setForeground(BMC_NAVY);
        chartTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        chartWrap.add(chartTitle, BorderLayout.NORTH);
        chart.setPreferredSize(new Dimension(0, 180));
        chartWrap.add(chart, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.add(grid,      BorderLayout.NORTH);
        center.add(chartWrap, BorderLayout.CENTER);
        add(new JScrollPane(center), BorderLayout.CENTER);

        JButton bRefresh = new JButton("Refresh KPIs");
        bRefresh.addActionListener(e -> reload());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT));
        south.setOpaque(false);
        south.add(bRefresh);
        add(south, BorderLayout.SOUTH);

        reload();
    }

    private void reload() {
        grid.removeAll();
        int fid = farmer.getUserId();

        // Livestock breakdown
        List<Livestock> animals = new LivestockDAO().findByFarmer(fid);
        Map<String,Integer> byStatus = new HashMap<>();
        for (Livestock l : animals) {
            String s = l.getLifecycleStatus() == null ? "REGISTERED" : l.getLifecycleStatus();
            byStatus.merge(s, 1, Integer::sum);
        }
        grid.add(kpi("My livestock", String.valueOf(animals.size()),
                "all animals on your herd", BMC_NAVY));
        grid.add(kpi("Registered",   String.valueOf(byStatus.getOrDefault("REGISTERED", 0)),
                "not yet booked",    BMC_NAVY));
        grid.add(kpi("Booked",       String.valueOf(byStatus.getOrDefault("BOOKED", 0)),
                "scheduled for slaughter", BMC_GOLD));
        grid.add(kpi("Paid",         String.valueOf(byStatus.getOrDefault("PAID", 0)),
                "fully completed", OK_GREEN));

        // Bookings breakdown
        Map<String,Integer> bookingsByStatus = new HashMap<>();
        for (Booking b : new BookingDAO().findByFarmer(fid)) {
            bookingsByStatus.merge(b.getStatus() == null ? "PENDING" : b.getStatus(), 1, Integer::sum);
        }
        grid.add(kpi("Bookings: pending",   String.valueOf(bookingsByStatus.getOrDefault("PENDING", 0)),
                "awaiting BMC confirmation",
                bookingsByStatus.getOrDefault("PENDING", 0) == 0 ? OK_GREEN : BMC_GOLD));
        grid.add(kpi("Bookings: confirmed", String.valueOf(bookingsByStatus.getOrDefault("CONFIRMED", 0)),
                "ready for delivery", OK_GREEN));
        grid.add(kpi("Bookings: cancelled", String.valueOf(bookingsByStatus.getOrDefault("CANCELLED", 0)),
                "rejected / cancelled",
                bookingsByStatus.getOrDefault("CANCELLED", 0) == 0 ? OK_GREEN : WARN_RED));

        // Earnings
        FarmerEarnings e = loadEarnings(fid);
        grid.add(kpi("Earned this month",
                "BWP " + String.format("%,.2f", e.bwpThisMonth),
                e.paidThisMonth + " payment(s)", BMC_NAVY));
        grid.add(kpi("Lifetime earnings",
                "BWP " + String.format("%,.2f", e.bwpAllTime),
                e.paidAllTime + " payment(s) on record", BMC_NAVY));
        grid.add(kpi("Last payment",
                e.lastPaymentBwp == null ? "-" : "BWP " + String.format("%,.2f", e.lastPaymentBwp),
                e.lastPaymentDate == null ? "no payments yet" : "received " + e.lastPaymentDate,
                BMC_NAVY));
        grid.add(kpi("Avg days to be paid",
                e.avgDaysToPay == null ? "-" : String.format("%.1f", e.avgDaysToPay),
                "BMC SLA target: " + PaymentDAO.PAYMENT_SLA_DAYS + " days",
                e.avgDaysToPay == null ? BMC_NAVY
                        : (e.avgDaysToPay <= PaymentDAO.PAYMENT_SLA_DAYS ? OK_GREEN : WARN_RED)));

        // Compliance for my herd
        ComplianceCounts cc = loadComplianceCounts(fid);
        grid.add(kpi("Compliance: missing", String.valueOf(cc.missing),
                "animals with NO vet check",
                cc.missing == 0 ? OK_GREEN : WARN_RED));
        grid.add(kpi("Compliance: expired", String.valueOf(cc.expired),
                "checks past 90 days",
                cc.expired == 0 ? OK_GREEN : WARN_RED));
        grid.add(kpi("Compliance: valid",   String.valueOf(cc.valid),
                "currently certified",
                cc.valid == animals.size() && animals.size() > 0 ? OK_GREEN : BMC_GOLD));

        chart.setData(loadLastSixPayments(fid));
        grid.revalidate();
        grid.repaint();
    }

    // ----------------- DB helpers (farmer-scoped) -----------------

    private static final class FarmerEarnings {
        double bwpThisMonth; int paidThisMonth;
        double bwpAllTime;   int paidAllTime;
        Double lastPaymentBwp; java.sql.Date lastPaymentDate;
        Double avgDaysToPay;
    }

    private FarmerEarnings loadEarnings(int farmerId) {
        FarmerEarnings out = new FarmerEarnings();
        Connection c = DBConnection.getConnection();

        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*), COALESCE(SUM(COALESCE(net_amount, amount)),0) "
              + "FROM payments WHERE farmer_id=? AND status='PAID' "
              + "AND YEAR(payment_date)=YEAR(CURDATE()) "
              + "AND MONTH(payment_date)=MONTH(CURDATE())")) {
            ps.setInt(1, farmerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) { out.paidThisMonth = rs.getInt(1); out.bwpThisMonth = rs.getDouble(2); }
            }
        } catch (SQLException ex) { ex.printStackTrace(); }

        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*), COALESCE(SUM(COALESCE(net_amount, amount)),0) "
              + "FROM payments WHERE farmer_id=? AND status='PAID'")) {
            ps.setInt(1, farmerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) { out.paidAllTime = rs.getInt(1); out.bwpAllTime = rs.getDouble(2); }
            }
        } catch (SQLException ex) { ex.printStackTrace(); }

        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COALESCE(net_amount, amount), DATE(payment_date) "
              + "FROM payments WHERE farmer_id=? AND status='PAID' "
              + "ORDER BY payment_date DESC LIMIT 1")) {
            ps.setInt(1, farmerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) { out.lastPaymentBwp = rs.getDouble(1); out.lastPaymentDate = rs.getDate(2); }
            }
        } catch (SQLException ex) { ex.printStackTrace(); }

        try (PreparedStatement ps = c.prepareStatement(
                "SELECT AVG(DATEDIFF(p.paid_at, s.slaughter_date)) "
              + "FROM payments p JOIN slaughter_records s ON p.record_id=s.record_id "
              + "WHERE p.farmer_id=? AND p.paid_at IS NOT NULL")) {
            ps.setInt(1, farmerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    double v = rs.getDouble(1);
                    if (!rs.wasNull()) out.avgDaysToPay = v;
                }
            }
        } catch (SQLException ex) { ex.printStackTrace(); }

        return out;
    }

    private static final class ComplianceCounts { int valid, expired, missing; }

    private ComplianceCounts loadComplianceCounts(int farmerId) {
        ComplianceCounts out = new ComplianceCounts();
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT "
              + "  SUM(CASE WHEN cc.check_id IS NULL THEN 1 ELSE 0 END) AS missing, "
              + "  SUM(CASE WHEN cc.check_id IS NOT NULL AND cc.expires_at < CURDATE() THEN 1 ELSE 0 END) AS expired, "
              + "  SUM(CASE WHEN cc.check_id IS NOT NULL AND cc.expires_at >= CURDATE() THEN 1 ELSE 0 END) AS valid "
              + "FROM livestock l "
              + "LEFT JOIN compliance_checks cc ON cc.livestock_id = l.livestock_id "
              + "WHERE l.farmer_id=?")) {
            ps.setInt(1, farmerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    out.missing = rs.getInt("missing");
                    out.expired = rs.getInt("expired");
                    out.valid   = rs.getInt("valid");
                }
            }
        } catch (SQLException ex) { ex.printStackTrace(); }
        return out;
    }

    private double[] loadLastSixPayments(int farmerId) {
        java.util.List<Double> tmp = new java.util.ArrayList<>();
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "SELECT COALESCE(net_amount, amount) FROM payments "
              + "WHERE farmer_id=? AND status='PAID' "
              + "ORDER BY payment_date DESC LIMIT 6")) {
            ps.setInt(1, farmerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) tmp.add(rs.getDouble(1));
            }
        } catch (SQLException ex) { ex.printStackTrace(); }
        // reverse so chart goes left=oldest -> right=newest
        double[] arr = new double[tmp.size()];
        for (int i = 0; i < tmp.size(); i++) arr[i] = tmp.get(tmp.size() - 1 - i);
        return arr;
    }

    private JComponent kpi(String label, String value, String sub, Color valueColor) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(BMC_LIGHT);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, valueColor),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));

        JLabel lLabel = new JLabel(label.toUpperCase());
        lLabel.setForeground(BMC_NAVY);
        lLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        card.add(lLabel, BorderLayout.NORTH);

        JLabel lValue = new JLabel(value);
        lValue.setForeground(valueColor);
        lValue.setFont(new Font("SansSerif", Font.BOLD, 22));
        card.add(lValue, BorderLayout.CENTER);

        JLabel lSub = new JLabel(sub);
        lSub.setForeground(new Color(90, 100, 110));
        lSub.setFont(new Font("SansSerif", Font.PLAIN, 11));
        card.add(lSub, BorderLayout.SOUTH);

        card.setPreferredSize(new Dimension(220, 110));
        return card;
    }

    /** Tiny Swing-only bar chart so we don't add a charting library. */
    private static class BarChart extends JPanel {
        private double[] data = new double[0];
        BarChart() { setOpaque(false); }
        void setData(double[] d) { this.data = d == null ? new double[0] : d; repaint(); }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            int padL = 50, padR = 14, padT = 10, padB = 28;
            g2.setColor(BMC_LIGHT);
            g2.fillRoundRect(0, 0, w, h, 10, 10);
            g2.setColor(new Color(220, 224, 230));
            g2.drawLine(padL, h - padB, w - padR, h - padB);
            g2.drawLine(padL, padT,       padL,    h - padB);

            if (data.length == 0) {
                g2.setColor(new Color(120, 130, 140));
                g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
                g2.drawString("No payments yet.", padL + 12, h / 2);
                g2.dispose();
                return;
            }

            double max = 0;
            for (double v : data) max = Math.max(max, v);
            if (max <= 0) max = 1;

            int chartW = w - padL - padR;
            int chartH = h - padT - padB;
            int gap   = 10;
            int barW  = Math.max(12, (chartW - gap * (data.length + 1)) / Math.max(1, data.length));

            g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
            g2.setColor(new Color(120, 130, 140));
            g2.drawString(String.format("%,.0f", max), 6, padT + 10);
            g2.drawString("0",                          6, h - padB - 2);

            for (int i = 0; i < data.length; i++) {
                int x = padL + gap + i * (barW + gap);
                int barH = (int) Math.round((data[i] / max) * chartH);
                int y = h - padB - barH;
                g2.setColor(BMC_NAVY);
                g2.fillRoundRect(x, y, barW, barH, 6, 6);
                g2.setColor(BMC_GOLD);
                g2.fillRoundRect(x, y, barW, Math.min(6, barH), 6, 6);

                g2.setColor(new Color(60, 70, 85));
                g2.drawString(String.format("%,.0f", data[i]), x, y - 2);
                g2.drawString("#" + (i + 1), x + barW / 2 - 8, h - padB + 14);
            }
            g2.dispose();
        }
    }
}
