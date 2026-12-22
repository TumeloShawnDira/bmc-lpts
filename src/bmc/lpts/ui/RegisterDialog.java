package bmc.lpts.ui;

import bmc.lpts.dao.UserDAO;
import bmc.lpts.model.User;
import bmc.lpts.modules.RegexModule;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Polished farmer-registration dialog.
 * Header strip in BMC navy/gold, generous spacing, helper text under fields.
 */
public class RegisterDialog extends JDialog {

    public RegisterDialog(Frame owner) {
        super(owner, "Register New Farmer", true);
        setSize(540, 600);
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
        h.setBorder(new EmptyBorder(20, 26, 22, 26));
        JLabel l = new JLabel("<html><div style='color:white;'>"
                + "<div style='font-size:9pt; letter-spacing:2px; color:#E5C97A;'>JOIN BMC LPTS</div>"
                + "<div style='font-size:18pt; font-weight:bold; margin-top:4px;'>Farmer Registration</div>"
                + "<div style='color:#D8E2F0; font-size:10pt; margin-top:4px;'>"
                + "Create your account to book slots and receive same-day EFT payouts.</div>"
                + "</div></html>");
        h.add(l, BorderLayout.WEST);
        return h;
    }

    private JComponent buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UITheme.CARD);
        form.setBorder(new EmptyBorder(22, 30, 22, 30));

        JTextField     tUser  = field();
        JPasswordField tPass  = passField();
        JTextField     tName  = field();
        JTextField     tPhone = field(); tPhone.setText("+267");
        JTextField     tEmail = field();
        JTextField     tBank  = field();

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1; g.gridx = 0; g.insets = new Insets(0, 0, 4, 0);

        int y = 0;
        addRow(form, g, y++, "Username",      tUser,  null);
        addRow(form, g, y++, "Password",      tPass,  "8+ chars with upper, lower, digit");
        addRow(form, g, y++, "Full name",     tName,  null);
        addRow(form, g, y++, "Phone",         tPhone, "Botswana format: +267########");
        addRow(form, g, y++, "Email",         tEmail, "Optional, used for password recovery");
        addRow(form, g, y++, "Bank account",  tBank,  "Used for EFT payouts");

        JButton btnSave   = UITheme.primaryButton("Create account");
        JButton btnCancel = UITheme.ghostButton("Cancel");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(btnCancel); buttons.add(btnSave);

        g.gridy = y; g.insets = new Insets(14, 0, 0, 0);
        form.add(buttons, g);

        btnCancel.addActionListener(e -> dispose());
        btnSave.addActionListener(e -> {
            if (!RegexModule.isValidBotswanaPhone(tPhone.getText().trim())) {
                JOptionPane.showMessageDialog(this, "Invalid Botswana phone format. Use +267########.");
                return;
            }
            if (!tEmail.getText().isBlank() && !RegexModule.isValidEmail(tEmail.getText().trim())) {
                JOptionPane.showMessageDialog(this, "Invalid email address.");
                return;
            }
            String pw = new String(tPass.getPassword());
            if (!RegexModule.isStrongPassword(pw)) {
                JOptionPane.showMessageDialog(this, "Weak password. Need 8+ chars with upper, lower, digit.");
                return;
            }
            User u = new User();
            u.setUsername(tUser.getText().trim());
            u.setPassword(pw);
            u.setFullName(tName.getText().trim());
            u.setRole("FARMER");
            u.setPhone(tPhone.getText().trim());
            u.setEmail(tEmail.getText().trim());
            u.setBankAccount(tBank.getText().trim());

            if (new UserDAO().register(u)) {
                JOptionPane.showMessageDialog(this, "Farmer registered successfully.");
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Registration failed (username may exist).");
            }
        });

        return form;
    }

    private void addRow(JPanel form, GridBagConstraints g, int y, String label,
                        JComponent field, String helper) {
        JLabel l = new JLabel(label);
        l.setForeground(UITheme.NAVY);
        l.setFont(UITheme.FONT_HEADER);
        g.gridy = y * 3;     g.insets = new Insets(8, 0, 4, 0);  form.add(l,     g);
        g.gridy = y * 3 + 1; g.insets = new Insets(0, 0, 0, 0);  form.add(field, g);
        if (helper != null) {
            JLabel h = new JLabel(helper);
            h.setForeground(UITheme.INK_SOFT);
            h.setFont(UITheme.FONT_SMALL);
            g.gridy = y * 3 + 2; g.insets = new Insets(2, 2, 0, 0); form.add(h, g);
        }
    }

    private JTextField field() {
        JTextField t = new JTextField();
        styleInput(t);
        return t;
    }
    private JPasswordField passField() {
        JPasswordField t = new JPasswordField();
        styleInput(t);
        return t;
    }
    private void styleInput(JTextField t) {
        t.setFont(UITheme.FONT_BASE.deriveFont(13.5f));
        t.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(7, 11, 7, 11)));
        t.setBackground(UITheme.CARD);
        t.setPreferredSize(new Dimension(0, 38));
    }
}
