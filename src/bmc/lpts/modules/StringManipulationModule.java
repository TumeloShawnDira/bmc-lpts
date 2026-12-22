package bmc.lpts.modules;

import java.util.Arrays;

/**
 * MODULE 1: STRING MANIPULATIONS
 * Demonstrates concatenation, substring, replace, comparison,
 * equality checks, pattern matching, and splitting using java.lang.String.
 *
 * Practical use in LPTS: cleaning ear-tags, building payment references,
 * parsing CSV vaccination records, formatting farmer names.
 */
public class StringManipulationModule {

    /** Concatenation using +, concat() and StringBuilder. */
    public static String buildPaymentReference(String farmerName, int paymentId) {
        String prefix = "BMC".concat("-PAY-");
        StringBuilder sb = new StringBuilder();
        sb.append(prefix)
          .append(farmerName.toUpperCase().replaceAll("\\s+", ""))
          .append("-")
          .append(paymentId);
        return sb.toString();
    }

    /** Demonstrates substring, length, charAt, indexOf, lastIndexOf. */
    public static String parseEarTagRegion(String earTag) {
        // Example: "BW-LOB-0001" -> "LOB"
        int first = earTag.indexOf('-');
        int last  = earTag.lastIndexOf('-');
        if (first == -1 || last == -1 || first == last) return "UNKNOWN";
        return earTag.substring(first + 1, last);
    }

    /** Modifying a string: replace, toUpperCase, toLowerCase, trim, strip. */
    public static String cleanFarmerName(String raw) {
        if (raw == null) return "";
        return raw.strip()
                  .replaceAll("\\s+", " ")
                  .replace("Mr.", "")
                  .replace("Mrs.", "")
                  .trim();
    }

    /** Comparison: equals, equalsIgnoreCase, compareTo, startsWith, endsWith, contains. */
    public static String compareEarTags(String a, String b) {
        StringBuilder out = new StringBuilder();
        out.append("equals: ").append(a.equals(b)).append('\n');
        out.append("equalsIgnoreCase: ").append(a.equalsIgnoreCase(b)).append('\n');
        out.append("compareTo: ").append(a.compareTo(b)).append('\n');
        out.append("startsWith 'BW': ").append(a.startsWith("BW")).append('\n');
        out.append("endsWith '01': ").append(a.endsWith("01")).append('\n');
        out.append("contains 'LOB': ").append(a.contains("LOB")).append('\n');
        return out.toString();
    }

    /** String.matches() - quick pattern check. */
    public static boolean isValidEarTag(String tag) {
        // Format BW-XXX-#### e.g. BW-LOB-0001
        return tag != null && tag.matches("^BW-[A-Z]{3}-\\d{4}$");
    }

    /** Splitting strings: split() and join(). */
    public static String[] splitVaccinations(String csv) {
        if (csv == null || csv.isBlank()) return new String[0];
        return csv.split("\\s*,\\s*");
    }

    public static String joinVaccinations(String[] vaccines) {
        return String.join(", ", Arrays.asList(vaccines));
    }

    /** Demonstrates String.format(), valueOf(), chars(), isEmpty(), isBlank(). */
    public static String formatPaymentLine(String farmer, double amount) {
        return String.format("Farmer: %-25s | Amount: BWP %,.2f", farmer, amount);
    }
}
