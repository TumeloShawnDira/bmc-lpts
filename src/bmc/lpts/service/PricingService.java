package bmc.lpts.service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Implements the BMC EU CDM cattle pricing framework
 * (effective 1 May 2027) including:
 *
 *   - Six target grades:  SP (Prime), SS (Super), S1, S2, S3, S4
 *   - Two weight bands:   under 160 kg, and 160 kg & above
 *   - A limited-time incentive scheme valid 1 May 2027 - 31 Aug 2027
 *   - A penalty of -P1.00 / kg for measles-affected carcasses
 *
 * The price returned is BWP per kilogram of carcass weight.
 */
public final class PricingService {

    public static final LocalDate INCENTIVE_START = LocalDate.of(2027, 5, 1);
    public static final LocalDate INCENTIVE_END   = LocalDate.of(2027, 8, 31);
    public static final double    MEASLES_PENALTY_PER_KG = 1.00;
    public static final int       WEIGHT_BAND_KG = 160;

    /** Price matrix keyed by grade -> {standard <160, standard >=160, incentive <160, incentive >=160}. */
    private static final Map<String, double[]> MATRIX = new LinkedHashMap<>();
    static {
        //                       below160  atLeast160  inc<160  inc>=160
        MATRIX.put("SP", new double[]{ 36.00, 48.00, 39.00, 51.00 });
        MATRIX.put("SS", new double[]{ 36.00, 46.00, 39.00, 49.00 });
        MATRIX.put("S1", new double[]{ 36.00, 41.00, 39.00, 44.00 });
        MATRIX.put("S2", new double[]{ 34.00, 38.00, 37.00, 41.00 });
        MATRIX.put("S3", new double[]{ 29.00, 37.00, 32.00, 40.00 });
        MATRIX.put("S4", new double[]{ 29.00, 33.00, 32.00, 36.00 });
    }

    private static final Map<String, String> LABELS = new LinkedHashMap<>();
    static {
        LABELS.put("SP", "SP - PRIME");
        LABELS.put("SS", "SS - SUPER");
        LABELS.put("S1", "S1 - GRADE 1");
        LABELS.put("S2", "S2 - GRADE 2");
        LABELS.put("S3", "S3 - GRADE 3");
        LABELS.put("S4", "S4 - GRADE 4");
    }

    private PricingService() {}

    public static String[] grades() {
        return MATRIX.keySet().toArray(new String[0]);
    }

    public static String label(String code) {
        return LABELS.getOrDefault(code, code);
    }

    /** Convenience: are we currently inside the incentive window? */
    public static boolean isIncentiveWindowToday() {
        LocalDate t = LocalDate.now();
        return !t.isBefore(INCENTIVE_START) && !t.isAfter(INCENTIVE_END);
    }

    /** Standard CDM price (no incentive, no measles penalty). */
    public static double basePricePerKg(String grade, double weightKg) {
        double[] row = row(grade);
        return weightKg >= WEIGHT_BAND_KG ? row[1] : row[0];
    }

    /** Incentive CDM price (no measles penalty). */
    public static double incentivePricePerKg(String grade, double weightKg) {
        double[] row = row(grade);
        return weightKg >= WEIGHT_BAND_KG ? row[3] : row[2];
    }

    public static double effectivePricePerKg(String grade, double weightKg,
                                             boolean applyIncentive, boolean measles) {
        double base = applyIncentive
                ? incentivePricePerKg(grade, weightKg)
                : basePricePerKg(grade, weightKg);
        if (measles) base -= MEASLES_PENALTY_PER_KG;
        return base;
    }

    public static double incentiveBonusPerKg(String grade, double weightKg, boolean applyIncentive) {
        if (!applyIncentive) return 0;
        return incentivePricePerKg(grade, weightKg) - basePricePerKg(grade, weightKg);
    }

    public static double totalAmount(String grade, double weightKg,
                                     boolean applyIncentive, boolean measles) {
        return effectivePricePerKg(grade, weightKg, applyIncentive, measles) * weightKg;
    }

    // ============================================================
    //  Statutory deductions (so the farmer payslip shows
    //  Gross -> Withholding tax -> BMC quality levy -> Net)
    // ============================================================

    /** Withholding tax: 10% of gross above this threshold. */
    public static final double WHT_THRESHOLD_BWP = 12_000.00;
    public static final double WHT_RATE          = 0.10;
    /** BMC quality levy: flat 1% of gross. */
    public static final double BMC_LEVY_RATE     = 0.01;

    /** Result of computing statutory deductions on a gross amount. */
    public static final class Deductions {
        public final double gross;
        public final double withholdingTax;
        public final double bmcLevy;
        public final double net;
        public Deductions(double gross, double wht, double levy) {
            this.gross = round(gross);
            this.withholdingTax = round(wht);
            this.bmcLevy = round(levy);
            this.net = round(gross - wht - levy);
        }
        private static double round(double v) { return Math.round(v * 100.0) / 100.0; }
    }

    /**
     * Compute the payslip line items for a gross BMC payment:
     *   gross  -> withholding tax (10% of the slice above P12,000)
     *          -> BMC quality levy (1% of gross)
     *          -> net payable to the farmer
     */
    public static Deductions computeDeductions(double gross) {
        double wht  = gross > WHT_THRESHOLD_BWP
                ? (gross - WHT_THRESHOLD_BWP) * WHT_RATE
                : 0.0;
        double levy = gross * BMC_LEVY_RATE;
        return new Deductions(gross, wht, levy);
    }

    private static double[] row(String grade) {
        double[] r = MATRIX.get(grade == null ? "" : grade.toUpperCase());
        if (r == null) throw new IllegalArgumentException("Unknown grade: " + grade);
        return r;
    }
}
