package bmc.lpts.ui;

import bmc.lpts.service.NotificationService;
import bmc.lpts.util.Config;

import javax.swing.*;
import java.awt.*;

/**
 * Modal dialog where ADMIN / STAFF configure the Gmail SMTP credentials
 * used to email farmers when a payment is processed.
 *
 * For Gmail you must:
 *   1. Turn on 2-Step Verification on the sending Google account.
 *   2. Generate a 16-character App Password at
 *        https://myaccount.google.com/apppasswords
 *      and paste it into the "Password" field below.
 *   3. Tick "Enable real SMTP sending" and click Save.
 *
 * Without this configuration the system falls back to the original
 * console-only simulated send (so the rest of the app keeps working).
 */
public class SmtpSettingsDialog extends JDialog {

    public SmtpSettingsDialog(Window owner) {
        super(owner, "Email (Gmail SMTP) Settings", ModalityType.APPLICATION_MODAL);

        JTextField     tHost    = new JTextField(Config.smtpHost(), 22);
        JTextField     tPort    = new JTextField(Config.smtpPort(), 6);
        JTextField     tUser    = new JTextField(Config.smtpUsername(), 22);
        JPasswordField tPass    = new JPasswordField(Config.smtpPassword(), 22);
        JTextField     tFrom    = new JTextField(Config.smtpFromName(), 22);
        JCheckBox      cEnabled = new JCheckBox("Enable real SMTP sending (otherwise emails are only logged to console)",
                                                Config.smtpEnabled());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.gridy = 0; form.add(new JLabel("SMTP host:"),         g);
        g.gridx = 1;              form.add(tHost,                            g);
        g.gridx = 0; g.gridy++;   form.add(new JLabel("SMTP port:"),         g);
        g.gridx = 1;              form.add(tPort,                            g);
        g.gridx = 0; g.gridy++;   form.add(new JLabel("Username (Gmail):"),  g);
        g.gridx = 1;              form.add(tUser,                            g);
        g.gridx = 0; g.gridy++;   form.add(new JLabel("App Password:"),      g);
        g.gridx = 1;              form.add(tPass,                            g);
        g.gridx = 0; g.gridy++;   form.add(new JLabel("From display name:"), g);
        g.gridx = 1;              form.add(tFrom,                            g);
        g.gridx = 0; g.gridy++; g.gridwidth = 2; form.add(cEnabled,          g);

        JTextArea help = new JTextArea(
            "Gmail requires an APP PASSWORD (NOT your normal account password):\n"
          + "  1. Enable 2-Step Verification on the Google account that will send emails.\n"
          + "  2. Visit https://myaccount.google.com/apppasswords\n"
          + "  3. Create an app password named 'BMC LPTS' and paste the 16-character code above.\n"
          + "  4. Tick 'Enable real SMTP sending' and click Save.\n\n"
          + "Once enabled, every payment processed by staff/admin will email the\n"
          + "farmer at the address stored on their user record.");
        help.setEditable(false);
        help.setOpaque(false);
        help.setFont(new Font("SansSerif", Font.PLAIN, 11));
        help.setForeground(new Color(70, 80, 90));
        g.gridx = 0; g.gridy++; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        form.add(help, g);

        JButton bSave = new JButton("Save");
        JButton bTest = new JButton("Send Test Email");
        JButton bCancel = new JButton("Close");

        bSave.addActionListener(e -> {
            Config.saveSmtp(tHost.getText(), tPort.getText(), tUser.getText(),
                    new String(tPass.getPassword()), tFrom.getText(), cEnabled.isSelected());
            JOptionPane.showMessageDialog(this, "SMTP settings saved.");
        });

        bTest.addActionListener(e -> {
            // Save first so the test reflects current values
            Config.saveSmtp(tHost.getText(), tPort.getText(), tUser.getText(),
                    new String(tPass.getPassword()), tFrom.getText(), true);
            String to = JOptionPane.showInputDialog(this,
                    "Send a test email to which address?",
                    tUser.getText());
            if (to == null || to.isBlank()) return;
            try {
                NotificationService.sendTestEmail(to.trim(),
                        "BMC LPTS - Test Email",
                        "This is a test email from the BMC LPTS Gmail SMTP integration.\n"
                      + "If you received this, payment notifications to farmers will work.");
                JOptionPane.showMessageDialog(this, "Test email sent to " + to);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "Test failed:\n" + ex.getMessage()
                      + "\n\nCheck the username, App Password, network and that\n"
                      + "the Google account has 2-Step Verification turned on.",
                        "SMTP test failed", JOptionPane.ERROR_MESSAGE);
            }
        });

        bCancel.addActionListener(e -> dispose());

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(bTest); south.add(bSave); south.add(bCancel);

        setLayout(new BorderLayout());
        add(form,  BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }
}
