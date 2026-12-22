package bmc.lpts.modules;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MODULE 2: REGULAR EXPRESSIONS
 * Covers regex notation, character classes, quantifiers,
 * Pattern + Matcher, search-and-replace within lists.
 *
 * Practical use in LPTS: validating ear-tags, phone numbers, emails,
 * extracting reference numbers, redacting sensitive data in reports.
 */
public class RegexModule {

    // Pre-compiled patterns (efficient for repeated use)
    public static final Pattern EAR_TAG_PATTERN =
        Pattern.compile("^BW-(LOB|MAU|FRA)-\\d{4}$");

    public static final Pattern BW_PHONE_PATTERN =
        Pattern.compile("^\\+267[0-9]{8}$");

    public static final Pattern EMAIL_PATTERN =
        Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public static final Pattern PAYMENT_REF_PATTERN =
        Pattern.compile("BMC-\\d{10,}");

    /** Validation using Pattern + Matcher. */
    public static boolean isValidEarTag(String tag) {
        return tag != null && EAR_TAG_PATTERN.matcher(tag).matches();
    }

    public static boolean isValidBotswanaPhone(String phone) {
        return phone != null && BW_PHONE_PATTERN.matcher(phone).matches();
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email).matches();
    }

    /** Search: find every payment reference inside a free-text report. */
    public static List<String> findAllPaymentReferences(String text) {
        List<String> refs = new ArrayList<>();
        Matcher m = PAYMENT_REF_PATTERN.matcher(text);
        while (m.find()) refs.add(m.group());
        return refs;
    }

    /** Character classes demo: count digits, letters, whitespace. */
    public static int[] characterStats(String s) {
        int digits = 0, letters = 0, whitespace = 0;
        for (char ch : s.toCharArray()) {
            String t = String.valueOf(ch);
            if (t.matches("\\d")) digits++;
            else if (t.matches("[a-zA-Z]")) letters++;
            else if (t.matches("\\s")) whitespace++;
        }
        return new int[]{digits, letters, whitespace};
    }

    /** Repetition operators demo: validates strength of a password. */
    public static boolean isStrongPassword(String pw) {
        // Min 8 chars, at least 1 upper, 1 lower, 1 digit
        return pw != null && pw.matches("^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d).{8,}$");
    }

    /** Search-and-replace within a list (e.g., redact phone numbers in reports). */
    public static List<String> redactPhonesInList(List<String> lines) {
        List<String> redacted = new ArrayList<>();
        for (String line : lines) {
            redacted.add(line.replaceAll("\\+267[0-9]{8}", "+267########"));
        }
        return redacted;
    }

    /** Splitting using regex. */
    public static String[] splitOnAnyDelimiter(String input) {
        // Splits on commas, semicolons, pipes or whitespace
        return input.split("[,;|\\s]+");
    }

    /** Extracts the first capture group from a string, e.g., region from ear-tag. */
    public static String extractRegion(String earTag) {
        Matcher m = EAR_TAG_PATTERN.matcher(earTag);
        return m.matches() ? m.group(1) : null;
    }
}
