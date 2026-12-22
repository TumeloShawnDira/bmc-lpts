package bmc.lpts.ui;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.BorderUIResource;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.JTableHeader;
import java.awt.*;

/**
 * UITheme - centralised "design system" for the whole BMC LPTS Swing app.
 *
 * Calling {@link #install()} from Main configures Nimbus + UIManager defaults so
 * EVERY panel (Login, Dashboard, Bookings, Livestock, Payments, Compliance,
 * Notifications, Documents, Audit, etc.) automatically picks up:
 *   - The BMC navy / gold / sand palette
 *   - Modern Segoe UI / SansSerif typography with comfortable line height
 *   - Rounded, padded buttons and form fields with focus rings
 *   - Striped tables with a navy header and gold selection
 *   - A slim, flat scroll bar
 *   - Soft gradient menu bar and friendlier menu items
 *
 * Helpers ({@link #primaryButton}, {@link #ghostButton}, {@link #card},
 * {@link #sectionTitle}, {@link #stripeTable}) make it easy to upgrade individual
 * screens without re-writing them.
 */
public final class UITheme {

    private UITheme() {}

    // -------- BMC palette --------
    public static final Color NAVY        = new Color(20, 48, 80);
    public static final Color NAVY_DARK   = new Color(12, 30, 52);
    public static final Color NAVY_SOFT   = new Color(40, 78, 120);
    public static final Color GOLD        = new Color(207, 161, 58);
    public static final Color GOLD_DARK   = new Color(170, 128, 35);
    public static final Color SAND        = new Color(248, 244, 232);
    public static final Color SURFACE     = new Color(250, 251, 253);
    public static final Color CARD        = Color.WHITE;
    public static final Color BORDER      = new Color(222, 228, 236);
    public static final Color INK         = new Color(28, 36, 48);
    public static final Color INK_SOFT    = new Color(96, 108, 124);
    public static final Color OK          = new Color(46, 130, 86);
    public static final Color WARN        = new Color(204, 122, 32);
    public static final Color DANGER      = new Color(190, 62, 62);
    public static final Color ROW_ALT     = new Color(247, 249, 252);

    public static final Font FONT_BASE    = pickFont(13, Font.PLAIN);
    public static final Font FONT_BOLD    = pickFont(13, Font.BOLD);
    public static final Font FONT_TITLE   = pickFont(20, Font.BOLD);
    public static final Font FONT_HEADER  = pickFont(12, Font.BOLD);
    public static final Font FONT_SMALL   = pickFont(11, Font.PLAIN);

    private static Font pickFont(int size, int style) {
        String[] prefs = {"Segoe UI", "SF Pro Text", "Inter", "Helvetica Neue", "Arial"};
        for (String name : prefs) {
            Font f = new Font(name, style, size);
            if (f.getFamily().equalsIgnoreCase(name)) return f;
        }
        return new Font("SansSerif", style, size);
    }

    /** Install Nimbus + BMC defaults. Call once from Main BEFORE any UI is built. */
    public static void install() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignore) {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignore2) {}
        }

        // Nimbus-specific tokens
        UIManager.put("control",          new ColorUIResource(SURFACE));
        UIManager.put("info",             new ColorUIResource(SAND));
        UIManager.put("nimbusBase",       new ColorUIResource(NAVY));
        UIManager.put("nimbusBlueGrey",   new ColorUIResource(new Color(214, 220, 230)));
        UIManager.put("nimbusLightBackground", new ColorUIResource(CARD));
        UIManager.put("nimbusFocus",      new ColorUIResource(GOLD));
        UIManager.put("nimbusSelectionBackground", new ColorUIResource(NAVY_SOFT));
        UIManager.put("nimbusSelection",  new ColorUIResource(GOLD));
        UIManager.put("text",             new ColorUIResource(INK));
        UIManager.put("menuText",         new ColorUIResource(Color.WHITE));

        // Typography for every widget
        FontUIResource f  = new FontUIResource(FONT_BASE);
        FontUIResource fb = new FontUIResource(FONT_BOLD);
        String[] fontKeys = {
            "Button.font", "ToggleButton.font", "Label.font", "TextField.font",
            "PasswordField.font", "TextArea.font", "ComboBox.font", "CheckBox.font",
            "RadioButton.font", "Table.font", "TableHeader.font", "List.font",
            "Tree.font", "TabbedPane.font", "TitledBorder.font", "MenuBar.font",
            "Menu.font", "MenuItem.font", "PopupMenu.font", "OptionPane.font",
            "OptionPane.messageFont", "OptionPane.buttonFont", "ToolBar.font",
            "ToolTip.font", "Spinner.font", "FormattedTextField.font"
        };
        for (String k : fontKeys) UIManager.put(k, f);
        UIManager.put("TableHeader.font", fb);
        UIManager.put("TitledBorder.font", fb);
        UIManager.put("Menu.font", fb);

        // Backgrounds & ink
        UIManager.put("Panel.background",       new ColorUIResource(SURFACE));
        UIManager.put("OptionPane.background",  new ColorUIResource(CARD));
        UIManager.put("Label.foreground",       new ColorUIResource(INK));

        // Buttons - keep BMC house style (black on gold/light), but nicer padding
        UIManager.put("Button.foreground",      new ColorUIResource(Color.BLACK));
        UIManager.put("Button.background",      new ColorUIResource(new Color(235, 240, 247)));
        UIManager.put("Button.contentMargins",  new InsetsUIResourceCompat(8, 16, 8, 16));
        UIManager.put("ToggleButton.foreground",new ColorUIResource(Color.BLACK));
        UIManager.put("ToggleButton.contentMargins", new InsetsUIResourceCompat(6, 12, 6, 12));

        // Text fields
        UIManager.put("TextField.background",      new ColorUIResource(CARD));
        UIManager.put("PasswordField.background",  new ColorUIResource(CARD));
        UIManager.put("FormattedTextField.background", new ColorUIResource(CARD));
        UIManager.put("TextArea.background",       new ColorUIResource(CARD));
        UIManager.put("TextField.contentMargins",  new InsetsUIResourceCompat(6, 10, 6, 10));
        UIManager.put("PasswordField.contentMargins", new InsetsUIResourceCompat(6, 10, 6, 10));

        // Tables
        UIManager.put("Table.background",          new ColorUIResource(CARD));
        UIManager.put("Table.alternateRowColor",   new ColorUIResource(ROW_ALT));
        UIManager.put("Table.gridColor",           new ColorUIResource(BORDER));
        UIManager.put("Table.selectionBackground", new ColorUIResource(new Color(232, 218, 175)));
        UIManager.put("Table.selectionForeground", new ColorUIResource(INK));
        UIManager.put("TableHeader.background",    new ColorUIResource(NAVY));
        UIManager.put("TableHeader.foreground",    new ColorUIResource(Color.WHITE));

        // Tabs / lists / tooltips
        UIManager.put("TabbedPane.selected",       new ColorUIResource(CARD));
        UIManager.put("TabbedPane.background",     new ColorUIResource(SAND));
        UIManager.put("List.background",           new ColorUIResource(CARD));
        UIManager.put("ToolTip.background",        new ColorUIResource(NAVY_DARK));
        UIManager.put("ToolTip.foreground",        new ColorUIResource(Color.WHITE));
        UIManager.put("ToolTip.border",            new BorderUIResource(
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        // Menu bar / items
        UIManager.put("MenuBar.background",        new ColorUIResource(NAVY));
        UIManager.put("MenuBar.foreground",        new ColorUIResource(Color.WHITE));
        UIManager.put("MenuBar.border",            new BorderUIResource(
                BorderFactory.createMatteBorder(0, 0, 3, 0, GOLD)));
        UIManager.put("Menu.background",           new ColorUIResource(NAVY));
        UIManager.put("Menu.foreground",           new ColorUIResource(Color.WHITE));
        UIManager.put("Menu.selectionBackground",  new ColorUIResource(NAVY_SOFT));
        UIManager.put("Menu.selectionForeground",  new ColorUIResource(GOLD));
        UIManager.put("MenuItem.background",       new ColorUIResource(CARD));
        UIManager.put("MenuItem.foreground",       new ColorUIResource(INK));
        UIManager.put("MenuItem.selectionBackground", new ColorUIResource(SAND));
        UIManager.put("MenuItem.selectionForeground", new ColorUIResource(NAVY));
        UIManager.put("PopupMenu.background",      new ColorUIResource(CARD));

        // Toolbar / scroll
        UIManager.put("ToolBar.background",        new ColorUIResource(SAND));
        UIManager.put("ScrollBar.thumb",           new ColorUIResource(new Color(190, 200, 215)));
        UIManager.put("ScrollBar.track",           new ColorUIResource(SURFACE));
        UIManager.put("ScrollPane.background",     new ColorUIResource(SURFACE));

        UIManager.put("ProgressBar.foreground",    new ColorUIResource(GOLD));
        UIManager.put("ProgressBar.background",    new ColorUIResource(SAND));
    }

    // ------------------------------------------------------------------
    // Helpers (optional - panels that adopt them get an even nicer look)
    // ------------------------------------------------------------------

    /** Filled gold call-to-action button. */
    public static JButton primaryButton(String text) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color top = getModel().isPressed() ? GOLD_DARK
                          : getModel().isRollover() ? new Color(225, 180, 80) : GOLD;
                g2.setPaint(new GradientPaint(0, 0, top, 0, getHeight(), GOLD_DARK));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(Color.BLACK);
        b.setFont(FONT_BOLD);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(9, 22, 9, 22));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Outline / secondary button (navy text, transparent fill). */
    public static JButton ghostButton(String text) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isRollover()) {
                    g2.setColor(new Color(NAVY.getRed(), NAVY.getGreen(), NAVY.getBlue(), 18));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                }
                g2.setColor(NAVY_SOFT);
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(NAVY);
        b.setFont(FONT_BOLD);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Subtle text-only link button. */
    public static JButton linkButton(String text) {
        JButton b = new JButton(text);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setForeground(NAVY);
        b.setFont(FONT_BASE);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Rounded white card with a soft border + drop-shadow look. */
    public static JPanel card() {
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0, 0, 0, 14));
                g2.fillRoundRect(2, 4, getWidth() - 4, getHeight() - 4, 18, 18);
                g2.setColor(CARD);
                g2.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 6, 18, 18);
                g2.setColor(BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 5, getHeight() - 7, 18, 18);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 22));
        return p;
    }

    /** Big section title with an accent bar. */
    public static JComponent sectionTitle(String text) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        JPanel bar = new JPanel();
        bar.setBackground(GOLD);
        bar.setPreferredSize(new Dimension(5, 24));
        JLabel l = new JLabel(text);
        l.setForeground(NAVY);
        l.setFont(FONT_TITLE);
        row.add(bar, BorderLayout.WEST);
        row.add(l,  BorderLayout.CENTER);
        row.setBorder(BorderFactory.createEmptyBorder(2, 0, 10, 0));
        return row;
    }

    /** Apply BMC striped/header styling to a JTable that was built elsewhere. */
    public static void stripeTable(JTable t) {
        t.setRowHeight(26);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFillsViewportHeight(true);
        t.setFont(FONT_BASE);
        t.setSelectionBackground(new Color(232, 218, 175));
        t.setSelectionForeground(INK);
        JTableHeader h = t.getTableHeader();
        h.setBackground(NAVY);
        h.setForeground(Color.WHITE);
        h.setFont(FONT_HEADER);
        h.setPreferredSize(new Dimension(0, 34));
        h.setReorderingAllowed(false);
    }

    // Tiny shim to avoid importing javax.swing.plaf.InsetsUIResource explicitly
    // and keep the file compact.
    private static final class InsetsUIResourceCompat extends javax.swing.plaf.InsetsUIResource {
        InsetsUIResourceCompat(int t, int l, int b, int r) { super(t, l, b, r); }
    }
}
