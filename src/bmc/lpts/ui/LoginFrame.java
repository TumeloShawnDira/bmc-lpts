package bmc.lpts.ui;

import bmc.lpts.dao.UserDAO;
import bmc.lpts.model.User;
import bmc.lpts.util.Config;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.InputStream;

/**
 * Modern split-screen login window.
 *  Left:  gradient BMC hero panel with cattle artwork & tagline.
 *  Right: clean white form with rounded inputs, gold "Sign in" CTA,
 *         show/hide password toggle, remember-me, register & forgot links.
 */
public class LoginFrame extends JFrame {

    private final JTextField     txtUser     = new JTextField(18);
    private final JPasswordField txtPass     = new JPasswordField(18);
    private final JCheckBox      chkRemember = new JCheckBox("Remember me");
    private final JToggleButton  btnShowPass = new JToggleButton("Show");
    private final char           defaultEcho;

    public LoginFrame() {
        setTitle("BMC LPTS - Sign in");
        setSize(900, 560);
        setMinimumSize(new Dimension(820, 520));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(UITheme.CARD);
        setLayout(new BorderLayout());

        defaultEcho = txtPass.getEchoChar();

        add(buildHero(), BorderLayout.WEST);
        add(buildForm(), BorderLayout.CENTER);
    }

    // --------------- left hero ---------------

    private JComponent buildHero() {
        JPanel hero = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, UITheme.NAVY,
                                              getWidth(), getHeight(), UITheme.NAVY_DARK));
                g2.fillRect(0, 0, getWidth(), getHeight());
                // decorative gold ribbon
                g2.setColor(new Color(UITheme.GOLD.getRed(), UITheme.GOLD.getGreen(),
                                      UITheme.GOLD.getBlue(), 40));
                g2.fillOval(-80, getHeight() - 220, 320, 320);
                g2.setColor(new Color(255, 255, 255, 14));
                g2.fillOval(getWidth() - 180, -120, 280, 280);
                g2.setColor(UITheme.GOLD);
                g2.fillRect(0, 0, 6, getHeight());
                g2.dispose();
            }
        };
        hero.setOpaque(false);
        hero.setPreferredSize(new Dimension(420, 0));
        hero.setBorder(new EmptyBorder(48, 44, 36, 44));

        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

        JLabel brand = new JLabel("BOTSWANA MEAT COMMISSION");
        brand.setForeground(UITheme.GOLD);
        brand.setFont(UITheme.FONT_HEADER.deriveFont(13f));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = new JLabel("<html>Livestock<br/>Procurement &amp;<br/>Traceability</html>");
        title.setForeground(Color.WHITE);
        title.setFont(UITheme.FONT_TITLE.deriveFont(34f));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("<html><div style='color:#D8E2F0; font-size:11pt; line-height:1.5; width:300px;'>"
                + "From farm to fork - one secure platform for booking slaughter slots, "
                + "tracking livestock, and same-day EFT payouts under the EU CDM framework.</div></html>");
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        inner.add(brand);
        inner.add(Box.createVerticalStrut(16));
        inner.add(title);
        inner.add(Box.createVerticalStrut(18));
        inner.add(sub);
        inner.add(Box.createVerticalStrut(28));

        JLabel cow = loadCow();
        if (cow != null) {
            cow.setAlignmentX(Component.LEFT_ALIGNMENT);
            inner.add(cow);
        }

        inner.add(Box.createVerticalGlue());

        JLabel footer = new JLabel("\u00a9 2026  BMC \u2022 EU CDM pricing effective 1 May 2027");
        footer.setForeground(new Color(255, 255, 255, 160));
        footer.setFont(UITheme.FONT_SMALL);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        inner.add(footer);

        hero.add(inner, BorderLayout.CENTER);
        return hero;
    }

    private JLabel loadCow() {
        try (InputStream in = getClass().getResourceAsStream("/bmc/lpts/resources/cow.png")) {
            if (in == null) return null;
            ImageIcon raw = new ImageIcon(javax.imageio.ImageIO.read(in));
            int w = 240;
            int h = (int) (w * raw.getIconHeight() / (double) raw.getIconWidth());
            Image scaled = raw.getImage().getScaledInstance(w, h, Image.SCALE_SMOOTH);
            JLabel l = new JLabel(new ImageIcon(scaled));
            l.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
            return l;
        } catch (Exception ex) {
            return null;
        }
    }

    // --------------- right form ---------------

    private JComponent buildForm() {
        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(UITheme.CARD);
        right.setBorder(new EmptyBorder(40, 56, 40, 56));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JLabel hello = new JLabel("Welcome back");
        hello.setFont(UITheme.FONT_TITLE.deriveFont(26f));
        hello.setForeground(UITheme.NAVY);
        hello.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Sign in to your BMC LPTS account.");
        sub.setForeground(UITheme.INK_SOFT);
        sub.setFont(UITheme.FONT_BASE);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setBorder(new EmptyBorder(4, 0, 22, 0));

        styleField(txtUser);
        styleField(txtPass);

        JLabel lUser = fieldLabel("Username");
        JLabel lPass = fieldLabel("Password");

        // Pre-fill remembered username
        String remembered = Config.rememberedUsername();
        if (remembered != null && !remembered.isEmpty()) {
            txtUser.setText(remembered);
            chkRemember.setSelected(true);
        }

        // Password row + show/hide
        btnShowPass.setFocusPainted(false);
        btnShowPass.setMargin(new Insets(2, 10, 2, 10));
        btnShowPass.setToolTipText("Reveal the password you typed so you can verify it");

        JPanel passRow = new JPanel(new BorderLayout(6, 0));
        passRow.setOpaque(false);
        passRow.add(txtPass, BorderLayout.CENTER);
        passRow.add(btnShowPass, BorderLayout.EAST);
        passRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        passRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        chkRemember.setOpaque(false);
        chkRemember.setFont(UITheme.FONT_BASE);
        chkRemember.setForeground(UITheme.INK);
        JButton btnForgot = UITheme.linkButton("Forgot password?");

        JPanel rowOpts = new JPanel(new BorderLayout());
        rowOpts.setOpaque(false);
        rowOpts.add(chkRemember, BorderLayout.WEST);
        rowOpts.add(btnForgot,   BorderLayout.EAST);
        rowOpts.setAlignmentX(Component.LEFT_ALIGNMENT);
        rowOpts.setBorder(new EmptyBorder(8, 0, 18, 0));

        JButton btnLogin = UITheme.primaryButton("Sign in");
        btnLogin.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnLogin.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        JLabel orLabel = new JLabel("New to BMC?");
        orLabel.setForeground(UITheme.INK_SOFT);
        orLabel.setFont(UITheme.FONT_SMALL);
        orLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        orLabel.setBorder(new EmptyBorder(22, 0, 6, 0));

        JButton btnRegister = UITheme.ghostButton("Register as a Farmer");
        btnRegister.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnRegister.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        JLabel hint = new JLabel("<html><div style='color:#7A8696; font-size:9pt; margin-top:18px;'>"
                + "<b>Demo accounts:</b> admin/admin123 \u2022 staff1/staff123 \u2022 vet1/vet123 \u2022 farmer1/farm123"
                + "</div></html>");
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(hello);
        form.add(sub);
        form.add(lUser);
        form.add(txtUser);
        form.add(Box.createVerticalStrut(14));
        form.add(lPass);
        form.add(passRow);
        form.add(rowOpts);
        form.add(btnLogin);
        form.add(orLabel);
        form.add(btnRegister);
        form.add(hint);

        // Constrain inner form width nicely
        form.setMaximumSize(new Dimension(380, Integer.MAX_VALUE));
        right.add(form);

        // Wire actions
        btnLogin.addActionListener(e -> doLogin());
        btnRegister.addActionListener(e -> new RegisterDialog(this).setVisible(true));
        btnForgot.addActionListener(e -> new ForgotPasswordDialog(this).setVisible(true));
        btnShowPass.addActionListener(e -> {
            if (btnShowPass.isSelected()) { txtPass.setEchoChar((char) 0); btnShowPass.setText("Hide"); }
            else                          { txtPass.setEchoChar(defaultEcho); btnShowPass.setText("Show"); }
        });
        getRootPane().setDefaultButton(btnLogin);
        return right;
    }

    private void styleField(JTextField t) {
        t.setFont(UITheme.FONT_BASE.deriveFont(14f));
        t.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        t.setBackground(UITheme.CARD);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        t.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(UITheme.NAVY);
        l.setFont(UITheme.FONT_HEADER);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(new EmptyBorder(0, 0, 6, 0));
        return l;
    }

    private void doLogin() {
        String u = txtUser.getText().trim();
        String p = new String(txtPass.getPassword());
        if (u.isEmpty() || p.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter username and password.");
            return;
        }
        User user = new UserDAO().authenticate(u, p);
        if (user == null) {
            JOptionPane.showMessageDialog(this, "Invalid credentials.",
                    "Login failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (chkRemember.isSelected()) Config.rememberUsername(u);
        else Config.clearRememberedUsername();
        dispose();
        SwingUtilities.invokeLater(() -> new MainFrame(user).setVisible(true));
    }
}
