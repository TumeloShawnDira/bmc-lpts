package bmc.lpts.modules;

import bmc.lpts.dao.PaymentDAO;
import javax.swing.*;
import java.awt.*;

/**
 * MODULE 5: GRAPHICS
 * Demonstrates Graphics context, color controls,
 * lines, rectangles, ovals, and polygons.
 *
 * Practical use in LPTS: simple analytics dashboard
 * showing slaughter counts and payments visually.
 */
public class GraphicsPanel extends JPanel {

    private final int slaughterCount;
    private final double paidThisMonth;

    public GraphicsPanel() {
        PaymentDAO dao = new PaymentDAO();
        this.slaughterCount = dao.totalSlaughterThisMonth();
        this.paidThisMonth = dao.totalPaidThisMonth();
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(700, 450));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);

        // Title
        g2.setColor(new Color(33, 64, 95));
        g2.setFont(new Font("SansSerif", Font.BOLD, 20));
        g2.drawString("BMC Monthly Operations Dashboard", 30, 35);

        // Horizontal line under title
        g2.setStroke(new BasicStroke(2));
        g2.drawLine(30, 45, 670, 45);

        // ----- Bar Chart: Slaughter count vs target -----
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2.setColor(Color.DARK_GRAY);
        g2.drawString("Slaughter Records (this month)", 30, 80);

        int target = 100;
        int barMaxWidth = 400;
        int actualWidth = (int) ((Math.min(slaughterCount, target) / (double) target) * barMaxWidth);

        // Background bar (rectangle)
        g2.setColor(new Color(220, 220, 220));
        g2.fillRect(30, 90, barMaxWidth, 30);
        // Foreground bar
        g2.setColor(new Color(46, 139, 87));
        g2.fillRect(30, 90, actualWidth, 30);
        // Border
        g2.setColor(Color.BLACK);
        g2.drawRect(30, 90, barMaxWidth, 30);
        g2.drawString(slaughterCount + " / " + target, 30 + barMaxWidth + 10, 110);

        // ----- Oval indicator: Payment health -----
        g2.setColor(Color.DARK_GRAY);
        g2.drawString("Total Paid This Month (BWP)", 30, 165);
        g2.setColor(paidThisMonth > 0 ? new Color(34, 139, 34) : new Color(178, 34, 34));
        g2.fillOval(30, 175, 40, 40);
        g2.setColor(Color.BLACK);
        g2.drawOval(30, 175, 40, 40);
        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        g2.drawString(String.format("BWP %,.2f", paidThisMonth), 80, 200);

        // ----- Polygon: Quality grade pyramid -----
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2.setColor(Color.DARK_GRAY);
        g2.drawString("Carcass Grade Distribution (illustrative)", 30, 250);

        int[] xs = {100, 250, 400, 250};
        int[] ys = {270, 270, 270, 380};
        g2.setColor(new Color(255, 165, 0, 180));
        g2.fillPolygon(xs, ys, 4);
        g2.setColor(Color.BLACK);
        g2.drawPolygon(xs, ys, 4);

        g2.drawString("Grade A", 95, 290);
        g2.drawString("Grade B", 240, 290);
        g2.drawString("Grade C", 385, 290);
        g2.drawString("Grade D", 240, 375);

        // ----- Footer line + ovals legend -----
        g2.setColor(new Color(33, 64, 95));
        g2.drawLine(30, 410, 670, 410);
        g2.setFont(new Font("SansSerif", Font.ITALIC, 11));
        g2.drawString("Botswana Meat Commission - LPTS Analytics", 30, 430);
    }
}
