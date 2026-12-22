package bmc.lpts.ui;

import bmc.lpts.model.User;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * MainFrame - top-level application window with menus, toolbar
 * and a central card panel that hosts each module.
 *
 * The set of menus, toolbar entries and cards visible to a user is
 * driven by their role:
 *
 *   ADMIN  - everything
 *   STAFF  - procurement, production, payments, notifications, vet assignments
 *   VET    - compliance (record checks for assigned farmers), notifications
 *   FARMER - my bookings, my livestock, my payments, my compliance, notifications
 *
 * The Tools menu (String / Regex / Graphics demos) was removed in line
 * with the BMC operational requirements; those demo source files are
 * kept in the project but are no longer wired into the user interface.
 */
public class MainFrame extends JFrame {

    private final User currentUser;
    private final JPanel cards = new JPanel(new CardLayout());
    private final JLabel statusBar = new JLabel(" Ready");

    /** Maps a card key -> human label for the toolbar quick-nav drop-down. */
    private final Map<String, String> visibleCards = new LinkedHashMap<>();

    public MainFrame(User user) {
        this.currentUser = user;
        setTitle("BMC - LPTS  |  Logged in as: " + user.getFullName() + " (" + user.getRole() + ")");
        setSize(1180, 760);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        buildCardContents();
        setJMenuBar(buildMenuBar());
        add(buildToolbar(), BorderLayout.NORTH);
        add(cards, BorderLayout.CENTER);

        statusBar.setOpaque(true);
        statusBar.setBackground(UITheme.NAVY);
        statusBar.setForeground(Color.WHITE);
        statusBar.setFont(UITheme.FONT_SMALL);
        statusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(2, 0, 0, 0, UITheme.GOLD),
                new EmptyBorder(6, 14, 6, 14)));
        add(statusBar, BorderLayout.SOUTH);

        show("HOME");
    }

    // ----------------- cards -----------------

    private void buildCardContents() {
        cards.removeAll();
        visibleCards.clear();

        addCard("HOME",          "Home",                       new HomePanel(currentUser));

        String role = currentUser.getRole();

        // Operations Dashboard - cross-departmental KPIs (staff/admin/vet)
        if (canViewDashboard(role)) {
            addCard("DASHBOARD", "Operations Dashboard",       new DashboardPanel(currentUser));
        }
        // Farmer-facing analytical dashboard (their own herd / earnings)
        if ("FARMER".equals(role)) {
            addCard("DASHBOARD", "My Dashboard",               new FarmerDashboardPanel(currentUser));
        }
        if (canBook(role)) {
            addCard("BOOK",      "Book Slaughter Slot",        new BookingPanel(currentUser));
            addCard("LIVESTOCK", "Capture Livestock",          new LivestockPanel(currentUser));
        }
        if (canSlaughter(role)) {
            addCard("SLAUGHTER", "Record Slaughter & Pay",     new SlaughterPanel(currentUser));
        }
        if (canViewPayments(role)) {
            addCard("PAYMENTS",  "Payments",                   new PaymentsPanel(currentUser));
        }
        // Compliance is visible to everyone but the panel shows different
        // content based on role
        addCard("COMPLIANCE",    "Compliance Checks",          new CompliancePanel(currentUser));
        // Documents are visible to farmers (own), vets (assigned farmers')
        // and staff/admin (all). Vets need them to verify movement permits etc.
        addCard("DOCUMENTS",     "Documents",                  new DocumentsPanel(currentUser));
        if (canAssignVets(role)) {
            addCard("ASSIGN",    "Vet -> Farmer Assignments",  new AssignmentsPanel());
        }
        addCard("NOTIFICATIONS", "Notifications",              new NotificationsPanel(currentUser));
        // Admin-only: full audit trail
        if (canViewAudit(role)) {
            addCard("AUDIT",     "Audit Log",                  new AuditLogPanel(currentUser));
        }
    }

    private void addCard(String key, String label, Component c) {
        cards.add(c, key);
        visibleCards.put(key, label);
    }

    // ----------------- menu bar -----------------

    private JMenuBar buildMenuBar() {
        JMenuBar mb = new JMenuBar();
        String role = currentUser.getRole();

        // File
        JMenu mFile = new JMenu("File");
        JMenuItem miHome   = item("Home",   e -> show("HOME"));
        JMenuItem miLogout = item("Logout", e -> { dispose(); new LoginFrame().setVisible(true); });
        JMenuItem miExit   = item("Exit",   e -> System.exit(0));
        mFile.add(miHome); mFile.addSeparator(); mFile.add(miLogout); mFile.add(miExit);
        mb.add(mFile);

        // Operations Dashboard (staff/admin/vet) or My Dashboard (farmer)
        if (canViewDashboard(role)) {
            JMenu mDash = new JMenu("Dashboard");
            mDash.add(item("Operations Dashboard", e -> show("DASHBOARD")));
            mb.add(mDash);
        } else if ("FARMER".equals(role)) {
            JMenu mDash = new JMenu("Dashboard");
            mDash.add(item("My Dashboard", e -> show("DASHBOARD")));
            mb.add(mDash);
        }

        // Procurement
        if (canBook(role)) {
            JMenu mProcure = new JMenu("Procurement");
            mProcure.add(item("Book Slaughter Slot", e -> show("BOOK")));
            mProcure.add(item("Capture Livestock",   e -> show("LIVESTOCK")));
            mb.add(mProcure);
        }

        // Production
        if (canSlaughter(role)) {
            JMenu mProd = new JMenu("Production");
            mProd.add(item("Record Slaughter & Pay", e -> show("SLAUGHTER")));
            mb.add(mProd);
        }

        // Payments
        if (canViewPayments(role)) {
            JMenu mPay = new JMenu("Payments");
            mPay.add(item("View Payments", e -> show("PAYMENTS")));
            mb.add(mPay);
        }

        // Compliance
        JMenu mComp = new JMenu("Compliance");
        mComp.add(item("Animal Compliance Checks", e -> show("COMPLIANCE")));
        if (canAssignVets(role)) {
            mComp.add(item("Vet -> Farmer Assignments", e -> show("ASSIGN")));
        }
        mb.add(mComp);

        // Documents
        JMenu mDocs = new JMenu("Documents");
        mDocs.add(item("Movement Permits / Declarations", e -> show("DOCUMENTS")));
        mb.add(mDocs);

        // Notifications
        JMenu mNotif = new JMenu("Notifications");
        mNotif.add(item("Email & SMS Log", e -> show("NOTIFICATIONS")));
        mb.add(mNotif);

        // Admin: audit trail + email settings
        if (canViewAudit(role)) {
            JMenu mAdmin = new JMenu("Admin");
            mAdmin.add(item("Audit Log", e -> show("AUDIT")));
            mAdmin.addSeparator();
            mAdmin.add(item("Email (Gmail SMTP) Settings...",
                    e -> new SmtpSettingsDialog(this).setVisible(true)));
            mb.add(mAdmin);
        } else if ("STAFF".equals(role)) {
            // Staff also need to be able to configure / test email
            JMenu mTools = new JMenu("Tools");
            mTools.add(item("Email (Gmail SMTP) Settings...",
                    e -> new SmtpSettingsDialog(this).setVisible(true)));
            mb.add(mTools);
        }

        // Help
        JMenu mHelp = new JMenu("Help");
        mHelp.add(item("About", e -> JOptionPane.showMessageDialog(this,
                "BMC - Livestock Procurement & Traceability System\n"
              + "University of Botswana - ISS 324\n"
              + "EU CDM pricing framework effective 1 May 2027\n\u00a9 2026")));
        mb.add(mHelp);

        return mb;
    }

    // ----------------- toolbar -----------------

    private JToolBar buildToolbar() {
        JToolBar tb = new JToolBar() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, UITheme.SAND, 0, getHeight(), new Color(238, 232, 214)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(UITheme.BORDER);
                g2.fillRect(0, getHeight() - 1, getWidth(), 1);
                g2.dispose();
            }
        };
        tb.setOpaque(false);
        tb.setFloatable(false);
        tb.setBorder(new EmptyBorder(8, 12, 8, 12));

        String[] keys   = visibleCards.keySet().toArray(new String[0]);
        String[] labels = visibleCards.values().toArray(new String[0]);

        JComboBox<String> combo = new JComboBox<>(labels);
        combo.setBackground(Color.WHITE);
        combo.setFont(UITheme.FONT_BASE);
        combo.setPreferredSize(new Dimension(260, 30));
        combo.addActionListener(e -> {
            int i = combo.getSelectedIndex();
            if (i >= 0 && i < keys.length) show(keys[i]);
        });

        JLabel quick = new JLabel("Quick navigate ");
        quick.setFont(UITheme.FONT_HEADER);
        quick.setForeground(UITheme.NAVY);
        tb.add(quick);
        tb.add(combo);
        tb.add(Box.createHorizontalStrut(14));

        JButton bHome = UITheme.ghostButton("Home");
        bHome.addActionListener(e -> show("HOME"));
        tb.add(bHome);
        tb.add(Box.createHorizontalStrut(8));

        JButton bRefresh = UITheme.ghostButton("Refresh");
        bRefresh.addActionListener(e -> {
            buildCardContents();
            show("HOME");
            statusBar.setText(" Refreshed");
        });
        tb.add(bRefresh);

        tb.add(Box.createHorizontalGlue());
        JLabel role = new JLabel(currentUser.getFullName() + "  \u2022  " + currentUser.getRole() + "   ");
        role.setForeground(UITheme.NAVY);
        role.setFont(UITheme.FONT_HEADER);
        tb.add(role);

        return tb;
    }

    private JMenuItem item(String text, java.awt.event.ActionListener l) {
        JMenuItem mi = new JMenuItem(text);
        mi.addActionListener(l);
        return mi;
    }

    private void show(String name) {
        ((CardLayout) cards.getLayout()).show(cards, name);
        statusBar.setText(" Module: " + name);
    }

    // ----------------- role helpers -----------------

    private static boolean canBook(String role)          { return "FARMER".equals(role) || "STAFF".equals(role) || "ADMIN".equals(role); }
    private static boolean canSlaughter(String role)     { return "STAFF".equals(role) || "ADMIN".equals(role); }
    private static boolean canViewPayments(String role)  { return "FARMER".equals(role) || "STAFF".equals(role) || "ADMIN".equals(role); }
    private static boolean canAssignVets(String role)    { return "STAFF".equals(role) || "ADMIN".equals(role); }
    private static boolean canViewDashboard(String role) { return "STAFF".equals(role) || "ADMIN".equals(role) || "VET".equals(role); }
    private static boolean canViewAudit(String role)     { return "ADMIN".equals(role); }
}
