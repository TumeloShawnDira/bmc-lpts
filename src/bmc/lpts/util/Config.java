package bmc.lpts.util;

import java.io.*;
import java.util.Properties;

/**
 * Lightweight on-disk configuration for "Remember Me" and SMTP settings.
 *
 * Stored under  ~/.lpts/config.properties
 *
 * Keys:
 *   remembered.username      -> last-logged-in username (no password)
 *   smtp.host                -> SMTP host (default smtp.gmail.com)
 *   smtp.port                -> SMTP port (default 587)
 *   smtp.username            -> Gmail address used to send mail
 *   smtp.password            -> Gmail APP PASSWORD (not the account password)
 *   smtp.from                -> From display name (defaults to "BMC Payments")
 *   smtp.enabled             -> "true" when real SMTP sending should be used
 */
public final class Config {

    private static final String DIR_NAME  = ".lpts";
    private static final String FILE_NAME = "config.properties";
    private static final String KEY_USER  = "remembered.username";

    private static final String KEY_SMTP_HOST     = "smtp.host";
    private static final String KEY_SMTP_PORT     = "smtp.port";
    private static final String KEY_SMTP_USER     = "smtp.username";
    private static final String KEY_SMTP_PASS     = "smtp.password";
    private static final String KEY_SMTP_FROM     = "smtp.from";
    private static final String KEY_SMTP_ENABLED  = "smtp.enabled";

    private Config() {}

    private static File configFile() {
        File dir = new File(System.getProperty("user.home"), DIR_NAME);
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, FILE_NAME);
    }

    // -------- remember-me --------

    public static void rememberUsername(String username) {
        Properties p = load();
        p.setProperty(KEY_USER, username == null ? "" : username);
        save(p);
    }

    public static void clearRememberedUsername() {
        Properties p = load();
        p.remove(KEY_USER);
        save(p);
    }

    public static String rememberedUsername() {
        return load().getProperty(KEY_USER, "");
    }

    // -------- SMTP --------

    public static String smtpHost()     { return load().getProperty(KEY_SMTP_HOST,    "smtp.gmail.com"); }
    public static String smtpPort()     { return load().getProperty(KEY_SMTP_PORT,    "587"); }
    public static String smtpUsername() { return load().getProperty(KEY_SMTP_USER,    ""); }
    public static String smtpPassword() { return load().getProperty(KEY_SMTP_PASS,    ""); }
    public static String smtpFromName() { return load().getProperty(KEY_SMTP_FROM,    "BMC Payments"); }
    public static boolean smtpEnabled() { return Boolean.parseBoolean(load().getProperty(KEY_SMTP_ENABLED, "false")); }

    public static void saveSmtp(String host, String port, String username,
                                String password, String fromName, boolean enabled) {
        Properties p = load();
        p.setProperty(KEY_SMTP_HOST,    host == null ? "" : host.trim());
        p.setProperty(KEY_SMTP_PORT,    port == null ? "587" : port.trim());
        p.setProperty(KEY_SMTP_USER,    username == null ? "" : username.trim());
        p.setProperty(KEY_SMTP_PASS,    password == null ? "" : password);
        p.setProperty(KEY_SMTP_FROM,    fromName == null ? "BMC Payments" : fromName.trim());
        p.setProperty(KEY_SMTP_ENABLED, Boolean.toString(enabled));
        save(p);
    }

    private static Properties load() {
        Properties p = new Properties();
        File f = configFile();
        if (f.exists()) {
            try (InputStream in = new FileInputStream(f)) { p.load(in); }
            catch (IOException ignore) {}
        }
        return p;
    }

    private static void save(Properties p) {
        try (OutputStream out = new FileOutputStream(configFile())) {
            p.store(out, "BMC LPTS - local user preferences");
        } catch (IOException ignore) {}
    }
}
