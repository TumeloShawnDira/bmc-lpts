package bmc.lpts.service;

import bmc.lpts.dao.NotificationDAO;
import bmc.lpts.dao.UserDAO;
import bmc.lpts.model.Notification;
import bmc.lpts.model.Payment;
import bmc.lpts.model.User;
import bmc.lpts.util.Config;

import java.util.Properties;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

/**
 * Sends payment notifications to a farmer over Email and SMS, and
 * persists every dispatch to the `notifications` table so it can be
 * audited and reviewed inside the app.
 *
 * Real SMTP / SMS gateways aren't wired up by default - the service
 * runs in "simulated" mode (writes to console + database). To use a
 * real gateway, replace the bodies of {@link #dispatchEmail} and
 * {@link #dispatchSms} with calls to your provider (e.g. JavaMail,
 * Twilio, etc.).
 */
public final class NotificationService {

    private static final NotificationDAO dao = new NotificationDAO();
    private static final UserDAO         users = new UserDAO();

    private NotificationService() {}

    /** Notify a farmer that a payment has been processed (email + SMS). */
    public static void notifyPaymentProcessed(int farmerId, Payment payment) {
        User farmer = users.findById(farmerId);
        if (farmer == null) return;

        String subject = "BMC Payment processed - " + payment.getReference();
        String body =
                "Dear " + farmer.getFullName() + ",\n\n"
              + "Your payment from the Botswana Meat Commission has been processed.\n\n"
              + String.format("Reference : %s%n", payment.getReference())
              + String.format("Amount    : BWP %,.2f%n", payment.getAmount())
              + String.format("Rate/kg   : BWP %.2f%n", payment.getRatePerKg())
              + String.format("Bonus/kg  : BWP %.2f%n", payment.getGradeBonus())
              + String.format("Status    : %s%n%n", payment.getStatus())
              + "Thank you for supplying BMC.\n";

        if (farmer.getEmail() != null && !farmer.getEmail().isBlank()) {
            sendEmail(farmer, subject, body);
        }
        if (farmer.getPhone() != null && !farmer.getPhone().isBlank()) {
            String sms = "BMC: Payment " + payment.getReference()
                    + " of BWP " + String.format("%,.2f", payment.getAmount())
                    + " has been processed for " + farmer.getFullName() + ".";
            sendSms(farmer, sms);
        }
    }

    public static void sendEmail(User user, String subject, String body) {
        boolean ok = dispatchEmail(user.getEmail(), subject, body);
        record(user, "EMAIL", user.getEmail(), subject, body, ok);
    }

    public static void sendSms(User user, String body) {
        boolean ok = dispatchSms(user.getPhone(), body);
        record(user, "SMS", user.getPhone(), "SMS", body, ok);
    }

    private static void record(User user, String channel, String recipient,
                               String subject, String body, boolean ok) {
        Notification n = new Notification();
        n.setUserId(user.getUserId());
        n.setChannel(channel);
        n.setRecipient(recipient);
        n.setSubject(subject);
        n.setMessage(body);
        n.setStatus(ok ? "SENT" : "FAILED");
        dao.save(n);
    }

    // ---------- transport adapters ----------

    /**
     * Sends an email via Gmail SMTP (or any SMTP server) when SMTP is
     * configured and enabled in {@link Config}. If SMTP is disabled
     * or not configured the email is logged to the console (so the
     * application still runs out of the box for development).
     */
    private static boolean dispatchEmail(String to, String subject, String body) {
        if (to == null || to.isBlank()) return false;

        if (!Config.smtpEnabled()
                || Config.smtpUsername().isBlank()
                || Config.smtpPassword().isBlank()) {
            // Fallback: simulated send (kept so the app still works
            // without a Gmail App Password configured).
            System.out.println("[EMAIL -> " + to + "] " + subject + "  (SMTP disabled - simulated)");
            System.out.println(body);
            System.out.println("--- end email ---");
            return true;
        }

        try {
            sendViaSmtp(to, subject, body);
            System.out.println("[EMAIL SENT -> " + to + "] " + subject);
            return true;
        } catch (Exception ex) {
            System.err.println("[EMAIL FAILED -> " + to + "] " + ex.getMessage());
            ex.printStackTrace();
            return false;
        }
    }

    /** Used by the SMTP Settings dialog to verify configuration. */
    public static void sendTestEmail(String to, String subject, String body) throws Exception {
        sendViaSmtp(to, subject, body);
    }

    private static void sendViaSmtp(String to, String subject, String body) throws Exception {
        final String host = Config.smtpHost();
        final String port = Config.smtpPort();
        final String user = Config.smtpUsername();
        final String pass = Config.smtpPassword();
        final String from = Config.smtpFromName();

        Properties props = new Properties();
        props.put("mail.smtp.auth",            "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host",            host);
        props.put("mail.smtp.port",            port);
        props.put("mail.smtp.ssl.protocols",   "TLSv1.2");
        // Trust Gmail's certificate
        props.put("mail.smtp.ssl.trust",       host);
        props.put("mail.smtp.connectiontimeout", "15000");
        props.put("mail.smtp.timeout",           "15000");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(user, pass);
            }
        });

        MimeMessage msg = new MimeMessage(session);
        msg.setFrom(new InternetAddress(user, from));
        msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
        msg.setSubject(subject);
        msg.setText(body, "UTF-8");
        Transport.send(msg);
    }

    private static boolean dispatchSms(String to, String body) {
        System.out.println("[SMS -> " + to + "] " + body);
        return true;
    }
}

