package bmc.lpts.ui;

import bmc.lpts.dao.BookingDAO;
import bmc.lpts.dao.ComplianceDAO;
import bmc.lpts.dao.PaymentDAO;
import bmc.lpts.model.User;
import javax.swing.*;
import java.awt.*;

/**
 * Operations Dashboard.
 *
 * Targets BMC's "data silos" pain-point: procurement, production,
 * compliance and payments live in separate spreadsheets today, so
 * nobody can see the full picture. This single panel reads from all
 * four domains and shows the cross-departmental KPIs that BMC
 * management actually need:
 *
 *   - Payment SLA health  (avg / max days to pay, overdue count)
 *   - Procurement throughput  (head + BWP paid this month)
 *   - Compliance freshness  (checks expiring in 7 days, expired)
 *   - Abattoir capacity utilisation today (Lobatse, Maun, Francistown)
 */
public class DashboardPanel extends JPanel {

    private static final Color BMC_NAVY  = new Color(33, 64, 95);
    private static final Color BMC_GOLD  = new Color(196, 154, 60);
    private static final Color BMC_LIGHT = new Color(245, 247, 250);
    private static final Color OK_GREEN  = new Color(60, 130, 80);
    private static final Color WARN_RED  = new Color(180, 50, 50);

    private final JPanel grid = new JPanel(new GridLayout(0, 4, 14, 14));

    public DashboardPanel(User user) {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        setBackground(Color.WHITE);

        JLabel title = new JLabel("Operations Dashboard  -  cross-departmental KPIs");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(BMC_NAVY);
        add(title, BorderLayout.NORTH);

        grid.setOpaque(false);
        JPanel scrollWrap = new JPanel(new BorderLayout());
        scrollWrap.setOpaque(false);
        scrollWrap.add(grid, BorderLayout.NORTH);
        add(new JScrollPane(scrollWrap), BorderLayout.CENTER);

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
        PaymentDAO.SlaStats sla     = new PaymentDAO().slaStats();
        ComplianceDAO        comp   = new ComplianceDAO();
        BookingDAO           bookDao = new BookingDAO();

        // Payments / SLA
        grid.add(kpi("Avg days to pay",
                String.format("%.1f", sla.avgDaysToPay),
                "BMC SLA target: " + PaymentDAO.PAYMENT_SLA_DAYS + " days",
                sla.avgDaysToPay <= PaymentDAO.PAYMENT_SLA_DAYS ? OK_GREEN : WARN_RED));
        grid.add(kpi("Worst case",
                sla.maxDaysToPay + " days",
                "longest farmer wait on file",
                sla.maxDaysToPay <= PaymentDAO.PAYMENT_SLA_DAYS ? OK_GREEN : WARN_RED));
        grid.add(kpi("Overdue payments",
                String.valueOf(sla.overdueCount),
                "slaughtered > " + PaymentDAO.PAYMENT_SLA_DAYS + " days, not paid",
                sla.overdueCount == 0 ? OK_GREEN : WARN_RED));
        grid.add(kpi("Paid this month",
                "BWP " + String.format("%,.2f", sla.bwpThisMonth),
                sla.paidThisMonth + " payments processed",
                BMC_NAVY));

        // Compliance
        int expSoon = comp.expiringSoon(7);
        int expired = comp.alreadyExpired();
        grid.add(kpi("Compliance: expiring",
                String.valueOf(expSoon),
                "valid checks expiring in 7 days",
                expSoon == 0 ? OK_GREEN : BMC_GOLD));
        grid.add(kpi("Compliance: EXPIRED",
                String.valueOf(expired),
                "vet must re-certify before pay",
                expired == 0 ? OK_GREEN : WARN_RED));

        // Abattoir capacity utilisation TODAY (Procurement / Booking domain)
        java.sql.Date today = new java.sql.Date(System.currentTimeMillis());
        for (String abattoir : new String[]{"LOBATSE", "MAUN", "FRANCISTOWN"}) {
            int cap   = bookDao.dailyCapacity(abattoir);
            int used  = bookDao.bookedOnDay(abattoir, today);
            int pct   = cap == 0 ? 0 : (int) Math.round(100.0 * used / cap);
            Color tone = pct >= 95 ? WARN_RED : (pct >= 80 ? BMC_GOLD : OK_GREEN);
            grid.add(kpi("Abattoir: " + abattoir,
                    used + " / " + cap,
                    pct + "% of today's capacity used",
                    tone));
        }

        grid.revalidate();
        grid.repaint();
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
        lValue.setFont(new Font("SansSerif", Font.BOLD, 24));
        card.add(lValue, BorderLayout.CENTER);

        JLabel lSub = new JLabel(sub);
        lSub.setForeground(new Color(90, 100, 110));
        lSub.setFont(new Font("SansSerif", Font.PLAIN, 11));
        card.add(lSub, BorderLayout.SOUTH);

        card.setPreferredSize(new Dimension(220, 110));
        return card;
    }
}
