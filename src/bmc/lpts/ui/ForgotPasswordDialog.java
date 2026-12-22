package bmc.lpts.ui;

import bmc.lpts.dao.UserDAO;
import bmc.lpts.model.User;
import bmc.lpts.modules.RegexModule;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Polished password-reset dialog. The user supplies username + email
 * on file; if they match we let them set a strong new password.
 */
public class ForgotPasswordDialog extends JDialog {

    public ForgotPasswordDialog(Frame owner) {
        super(owner, "Reset password", true);
        setSize(500, 480);
        setLocationRelativeTo(owner);
        getContentPane().setBackground(UITheme.CARD);
        setLayout(new BorderLayout());

        add(buildHeader(), BorderLayout.NORTH);
        add(buildForm(),   BorderLayout.CENTER);
    }

    private JComponent buildHeader() {
        JPanel h = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, UITheme.NAVY, getWidth(), 0, UITheme.NAVY_DARK));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(UITheme.GOLD);
                g2.fillRect(0, getHeight() - 4, getWidth(), 4);
                g2.dispose();
            }
        };
        h.setOpaque(false);
        h.setBorder(new EmptyBorder(18, 24, 20, 24));
        JLabel l = new JLabel("<html><div style='color:white;'>"
                + "<div style='font-size:9pt; letter-spacing:2px; color:#E5C97A;'>ACCOUNT RECOVERY</div>"
                + "<div style='font-size:17pt; font-weight:bold; margin-top:4px;'>Reset your password</div>"
                + "<div style='color:#D8E2F0; font-size:10pt; margin-top:4px;'>"
                + "Confirm your username and email, then choose a new password.</div>"
                + "</div></html>");
        h.add(l, BorderLayout.WEST);
        return h;
    }

    private JComponent buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UITheme.CARD);
        form.setBorder(new EmptyBorder(20, 28, 20, 28));

        JTextField     tUser  = field();
        JTextField     tEmail = field();
        JPasswordField tNew   = passField();
        JPasswordField tConf  = passField();

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1; g.gridx = 0;

        int y = 0;
        addRow(form, g, y++, "Username",       tUser,  null);
        addRow(form, g, y++, "Email on file",  tEmail, "Must match the email registered to your account");
        addRow(form, g, y++, "New password",   tNew,   "8+ chars with upper, lower, digit");
        addRow(form, g, y++, "Confirm password", tConf, null);

        JButton bReset  = UITheme.primaryButton("Reset password");
        JButton bCancel = UITheme.ghostButton("Cancel");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(bCancel); buttons.add(bReset);
        g.gridy = y * 3; g.insets = new Insets(16, 0, 0, 0);
        form.add(buttons, g);

        bCancel.addActionListener(e -> dispose());
        bReset.addActionListener(e -> {
            String username = tUser.getText().trim();
            String email    = tEmail.getText().trim();
            String pw       = new String(tNew.getPassword());
            String pw2      = new String(tConf.getPassword());

            if (username.isEmpty() || email.isEmpty() || pw.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Fill in every field."); return;
            }
            if (!pw.equals(pw2)) {
                JOptionPane.showMessageDialog(this, "Passwords do not match."); return;
            }
            if (!RegexModule.isStrongPassword(pw)) {
                JOptionPane.showMessageDialog(this, "Weak password. Need 8+ chars with upper, lower, digit."); return;
            }
            UserDAO dao = new UserDAO();
            User u = dao.findByUsernameAndEmail(username, email);
            if (u == null) {
                JOptionPane.showMessageDialog(this, "Username and email do not match any account.",
                        "Reset failed", JOptionPane.ERROR_MESSAGE); return;
            }
            if (dao.updatePassword(u.getUserId(), pw)) {
                JOptionPane.showMessageDialog(this,
                        "Password updated. You can now log in with your new password.",
                        "Reset successful", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Could not update the password. Please contact admin.",
                        "Reset failed", JOptionPane.ERROR_MESSAGE);
            }
        });
        return form;
    }

    private void addRow(JPanel form, GridBagConstraints g, int y, String label,
                        JComponent field, String helper) {
        JLabel l = new JLabel(label);
        l.setForeground(UITheme.NAVY);
        l.setFont(UITheme.FONT_HEADER);
        g.gridy = y * 3;     g.insets = new Insets(8, 0, 4, 0); form.add(l, g);
        g.gridy = y * 3 + 1; g.insets = new Insets(0, 0, 0, 0); form.add(field, g);
        if (helper != null) {
            JLabel h = new JLabel(helper);
            h.setForeground(UITheme.INK_SOFT);
            h.setFont(UITheme.FONT_SMALL);
            g.gridy = y * 3 + 2; g.insets = new Insets(2, 2, 0, 0); form.add(h, g);
        }
    }

    private JTextField field() { JTextField t = new JTextField(); styleInput(t); return t; }
    private JPasswordField passField() { JPasswordField t = new JPasswordField(); styleInput(t); return t; }
    private void styleInput(JTextField t) {
        t.setFont(UITheme.FONT_BASE.deriveFont(13.5f));
        t.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(7, 11, 7, 11)));
        t.setBackground(UITheme.CARD);
        t.setPreferredSize(new Dimension(0, 38));
    }
}
