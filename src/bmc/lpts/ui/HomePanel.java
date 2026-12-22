package bmc.lpts.ui;

import bmc.lpts.model.User;
import bmc.lpts.service.PricingService;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.io.InputStream;
import java.time.format.DateTimeFormatter;

/**
 * The home / landing page shown right after a successful login.
 *
 * Contents
 *  - A friendly welcome banner with the user's name and role.
 *  - A photograph of cattle alongside the official BMC quality and food-safety statement.
 *  - The 2027 announcement of the limited-time P3/kg incentive prices.
 *  - The full BMC EU CDM cattle-pricing matrix.
 *  - A brief "what's in this system" list so the user knows where to go.
 */
public class HomePanel extends JPanel {

    private static final Color BMC_NAVY  = new Color(33, 64, 95);
    private static final Color BMC_GOLD  = new Color(196, 154, 60);
    private static final Color BMC_LIGHT = new Color(245, 247, 250);

    public HomePanel(User user) {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        add(buildBanner(user), BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setBackground(Color.WHITE);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        content.add(buildHeroCard());
        content.add(Box.createVerticalStrut(16));
        content.add(buildAnnouncementCard());
        content.add(Box.createVerticalStrut(16));
        content.add(buildPricingCard());
        content.add(Box.createVerticalStrut(16));
        content.add(buildModulesCard(user));
        content.add(Box.createVerticalGlue());

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    // ------------- banner -------------

    private JComponent buildBanner(User user) {
        JPanel banner = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, BMC_NAVY, getWidth(), 0, new Color(15, 32, 50)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(BMC_GOLD);
                g2.fillRect(0, getHeight() - 4, getWidth(), 4);
                g2.dispose();
            }
        };
        banner.setOpaque(false);
        banner.setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));

        JLabel left = new JLabel("<html>"
                + "<div style='color:#FFFFFF;'>"
                + "<div style='font-size:12pt; letter-spacing:2px;'>BOTSWANA MEAT COMMISSION</div>"
                + "<div style='font-size:22pt; font-weight:bold; margin-top:4px;'>"
                + "Livestock Procurement &amp; Traceability System</div>"
                + "<div style='font-size:11pt; margin-top:8px;'>"
                + "Welcome, <b>" + escape(user.getFullName()) + "</b> &nbsp;-&nbsp; "
                + "Role: <b>" + escape(user.getRole()) + "</b></div>"
                + "</div></html>");
        banner.add(left, BorderLayout.WEST);

        JLabel right = new JLabel(
                "<html><div style='color:#F5F7FA; text-align:right; font-size:10pt;'>"
              + "<div>EU CDM Pricing Framework</div>"
              + "<div style='color:#FFD27F;'><b>Effective 1 May 2027</b></div>"
              + "<div style='margin-top:6px;'>"
              + (PricingService.isIncentiveWindowToday()
                    ? "Incentive scheme: <b style='color:#FFD27F;'>ACTIVE</b>"
                    : "Incentive window closed")
              + "</div></div></html>", SwingConstants.RIGHT);
        banner.add(right, BorderLayout.EAST);
        return banner;
    }

    // ------------- hero (cow image + quality statement) -------------

    private JComponent buildHeroCard() {
        JPanel card = card("BMC QUALITY AND FOOD SAFETY");

        JPanel inside = new JPanel(new BorderLayout(16, 0));
        inside.setBackground(Color.WHITE);
        inside.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));

        JLabel cow = loadCow();
        if (cow != null) inside.add(cow, BorderLayout.WEST);

        JLabel body = new JLabel("<html><div style='font-size:11pt; color:#222; line-height:1.5;'>"
                + "BMC quality and food safety management system is an integrated process that "
                + "includes selecting the finest raw materials, use of modern technology, disciplined "
                + "production process, attention to detail and most importantly, meticulously "
                + "maintaining high standards of safety, legality and quality."
                + "<br><br>"
                + "Our emphasis on quality assurance coupled with natural grazing on chemical-free "
                + "pastures ensures that our customers receive a product that is consistent and "
                + "always offers the highest eating quality, giving them a competitive edge."
                + "</div></html>");
        body.setVerticalAlignment(SwingConstants.TOP);
        inside.add(body, BorderLayout.CENTER);

        card.add(inside, BorderLayout.CENTER);
        return card;
    }

    private JLabel loadCow() {
        try (InputStream in = getClass().getResourceAsStream("/bmc/lpts/resources/cow.png")) {
            if (in == null) return null;
            ImageIcon raw = new ImageIcon(javax.imageio.ImageIO.read(in));
            int w = 320, h = (int) (w * raw.getIconHeight() / (double) raw.getIconWidth());
            Image scaled = raw.getImage().getScaledInstance(w, h, Image.SCALE_SMOOTH);
            JLabel l = new JLabel(new ImageIcon(scaled));
            l.setBorder(BorderFactory.createLineBorder(new Color(220, 225, 232), 1, true));
            return l;
        } catch (Exception ex) { return null; }
    }

    // ------------- announcement card -------------

    private JComponent buildAnnouncementCard() {
        JPanel card = card("BMC INTRODUCES P3/KG LIMITED-TIME INCENTIVE PRICES");
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("d MMMM yyyy");
        JLabel body = new JLabel("<html><div style='font-size:11pt; color:#222; line-height:1.55;'>"
                + "The Botswana Meat Commission (BMC) wishes to inform stakeholders of the following "
                + "amendments to the cattle pricing framework, effective <b>"
                + PricingService.INCENTIVE_START.format(fmt) + "</b>:"
                + "<ul style='margin-top:6px;'>"
                + "<li>The grade <b>P</b> has been re-introduced as <b>SP - PRIME</b>, the highest "
                + "    EU CDM target grade.</li>"
                + "<li>An additional <b>P3.00 / kg</b> incentive uplift is paid on top of the "
                + "    standard CDM rate for every grade and weight band.</li>"
                + "<li>The limited-time incentive scheme is valid until <b>"
                + PricingService.INCENTIVE_END.format(fmt) + "</b>, allowing BMC to take advantage "
                + "    of favourable selling-market prices and increased export demand.</li>"
                + "</ul>"
                + "<b style='color:#21405F;'>Note:</b> All conditionally released, measles-affected "
                + "carcasses will be penalised by deducting <b>P1.00 / kg</b> from the base price."
                + "</div></html>");
        body.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    // ------------- pricing matrix -------------

    private JComponent buildPricingCard() {
        JPanel card = card("BMC EU CDM PRICES WITH INCENTIVE  (BWP per kg)");

        DefaultTableModel model = new DefaultTableModel(
                new String[]{"Target grade", "Weight range (kg)", "Current CDM price", "New price with incentive"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        for (String code : PricingService.grades()) {
            String label  = PricingService.label(code);
            double base160 = PricingService.basePricePerKg(code, 200);
            double base    = PricingService.basePricePerKg(code, 100);
            double inc160  = PricingService.incentivePricePerKg(code, 200);
            double inc     = PricingService.incentivePricePerKg(code, 100);
            model.addRow(new Object[]{label, "160 and above",
                    String.format("P %.2f", base160), String.format("P %.2f", inc160)});
            model.addRow(new Object[]{"",    "< 160",
                    String.format("P %.2f", base),    String.format("P %.2f", inc)});
        }

        JTable table = new JTable(model);
        table.setRowHeight(24);
        table.setShowGrid(true);
        table.setGridColor(new Color(220, 225, 232));
        table.setFillsViewportHeight(true);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JTableHeader h = table.getTableHeader();
        h.setBackground(BMC_NAVY);
        h.setForeground(Color.WHITE);
        h.setFont(new Font("SansSerif", Font.BOLD, 12));
        h.setReorderingAllowed(false);

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));
        sp.setPreferredSize(new Dimension(0, 320));
        card.add(sp, BorderLayout.CENTER);
        return card;
    }

    // ------------- modules card -------------

    private JComponent buildModulesCard(User user) {
        JPanel card = card("WHAT YOU CAN DO HERE");
        StringBuilder sb = new StringBuilder("<html><div style='font-size:11pt; color:#222; line-height:1.6;'>");
        sb.append("<ul style='margin-top:0;'>");
        switch (user.getRole()) {
            case "FARMER":
                sb.append("<li><b>Procurement</b> - book a slaughter slot and capture your livestock details (ear-tag format BW-XXX-####)</li>");
                sb.append("<li><b>Compliance</b> - view the compliance checks recorded against your animals (each valid for 90 days)</li>");
                sb.append("<li><b>Payments</b> - view your own payslip (Gross / Withholding / BMC levy / Net) and EFT batch reference</li>");
                sb.append("<li><b>Notifications</b> - read email &amp; SMS messages BMC has sent you</li>");
                break;
            case "VET":
                sb.append("<li><b>Operations Dashboard</b> - cross-departmental KPIs for compliance, payments and capacity</li>");
                sb.append("<li><b>Compliance</b> - record, update or delete compliance checks for the farmers assigned to you</li>");
                sb.append("<li><b>Documents</b> - view movement permits, declarations and police permits supplied by your farmers</li>");
                sb.append("<li><b>Notifications</b> - review messages dispatched by the system</li>");
                break;
            case "STAFF":
                sb.append("<li><b>Operations Dashboard</b> - cross-departmental KPIs (payment SLA, compliance, abattoir utilisation)</li>");
                sb.append("<li><b>Procurement</b> - manage bookings, set animal weights and reconcile booked vs captured cattle</li>");
                sb.append("<li><b>Production</b> - record slaughter and trigger same-day EFT payments under the EU CDM matrix</li>");
                sb.append("<li><b>Payments &amp; Notifications</b> - oversee disbursements and customer messaging</li>");
                sb.append("<li><b>Compliance</b> - assign vets to farmers and monitor compliance checks</li>");
                break;
            default: // ADMIN
                sb.append("<li><b>Operations Dashboard</b> - one screen for cross-departmental KPIs</li>");
                sb.append("<li><b>Procurement, Production &amp; Payments</b> - full access to the operational pipeline</li>");
                sb.append("<li><b>Compliance</b> - assign vets, oversee animal compliance checks</li>");
                sb.append("<li><b>Notifications</b> - audit every email and SMS the system has sent</li>");
                sb.append("<li><b>Audit Log</b> - who did what, when (livestock add/delete, weight, compliance, payments)</li>");
        }
        sb.append("</ul></div></html>");
        JLabel body = new JLabel(sb.toString());
        body.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    // ------------- helpers -------------

    private JPanel card(String title) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 225, 232), 1, true),
                BorderFactory.createEmptyBorder(0, 0, 0, 0)));

        JLabel header = new JLabel("  " + title);
        header.setOpaque(true);
        header.setBackground(BMC_LIGHT);
        header.setForeground(BMC_NAVY);
        header.setFont(new Font("SansSerif", Font.BOLD, 13));
        header.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 8));
        p.add(header, BorderLayout.NORTH);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getMaximumSize().height));
        return p;
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
