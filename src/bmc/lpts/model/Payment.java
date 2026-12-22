package bmc.lpts.model;
import java.sql.Timestamp;

/**
 * A processed BMC payment. The "amount" field is the GROSS payable
 * (kept for backwards compatibility with the demo screens); the
 * gross / withholding-tax / BMC levy / net breakdown is what appears
 * on the farmer's payslip.
 *
 * batchRef + bankReference + paidAt let the BMC accounts office
 * group same-day payments into an EFT bank file.
 */
public class Payment {
    private int paymentId, recordId, farmerId;
    private double amount, ratePerKg, gradeBonus;
    private double grossAmount, withholdingTax, bmcLevy, netAmount;
    private String batchRef, bankReference;
    private Timestamp paidAt;
    private Timestamp paymentDate;
    private String status, reference, farmerName;

    public int getPaymentId() { return paymentId; }
    public void setPaymentId(int v) { this.paymentId = v; }
    public int getRecordId() { return recordId; }
    public void setRecordId(int v) { this.recordId = v; }
    public int getFarmerId() { return farmerId; }
    public void setFarmerId(int v) { this.farmerId = v; }
    public double getAmount() { return amount; }
    public void setAmount(double v) { this.amount = v; }
    public double getRatePerKg() { return ratePerKg; }
    public void setRatePerKg(double v) { this.ratePerKg = v; }
    public double getGradeBonus() { return gradeBonus; }
    public void setGradeBonus(double v) { this.gradeBonus = v; }
    public double getGrossAmount() { return grossAmount; }
    public void setGrossAmount(double v) { this.grossAmount = v; }
    public double getWithholdingTax() { return withholdingTax; }
    public void setWithholdingTax(double v) { this.withholdingTax = v; }
    public double getBmcLevy() { return bmcLevy; }
    public void setBmcLevy(double v) { this.bmcLevy = v; }
    public double getNetAmount() { return netAmount; }
    public void setNetAmount(double v) { this.netAmount = v; }
    public String getBatchRef() { return batchRef; }
    public void setBatchRef(String v) { this.batchRef = v; }
    public String getBankReference() { return bankReference; }
    public void setBankReference(String v) { this.bankReference = v; }
    public Timestamp getPaidAt() { return paidAt; }
    public void setPaidAt(Timestamp v) { this.paidAt = v; }
    public Timestamp getPaymentDate() { return paymentDate; }
    public void setPaymentDate(Timestamp v) { this.paymentDate = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public String getReference() { return reference; }
    public void setReference(String v) { this.reference = v; }
    public String getFarmerName() { return farmerName; }
    public void setFarmerName(String v) { this.farmerName = v; }
}
