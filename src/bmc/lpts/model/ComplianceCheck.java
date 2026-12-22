package bmc.lpts.model;

import java.sql.Timestamp;

public class ComplianceCheck {
    private int checkId, livestockId, vetId, farmerId;
    private boolean earTagOk, vaccinationOk, ageOk, weightOk, vetCertified, measlesFree;
    private String  status;     // COMPLIANT, NON_COMPLIANT
    private String  notes;
    private Timestamp checkedAt;
    private java.sql.Date expiresAt;

    // joined for display
    private String earTag, farmerName, vetName;

    public int getCheckId() { return checkId; }
    public void setCheckId(int v) { this.checkId = v; }
    public int getLivestockId() { return livestockId; }
    public void setLivestockId(int v) { this.livestockId = v; }
    public int getVetId() { return vetId; }
    public void setVetId(int v) { this.vetId = v; }
    public int getFarmerId() { return farmerId; }
    public void setFarmerId(int v) { this.farmerId = v; }
    public boolean isEarTagOk() { return earTagOk; }
    public void setEarTagOk(boolean v) { this.earTagOk = v; }
    public boolean isVaccinationOk() { return vaccinationOk; }
    public void setVaccinationOk(boolean v) { this.vaccinationOk = v; }
    public boolean isAgeOk() { return ageOk; }
    public void setAgeOk(boolean v) { this.ageOk = v; }
    public boolean isWeightOk() { return weightOk; }
    public void setWeightOk(boolean v) { this.weightOk = v; }
    public boolean isVetCertified() { return vetCertified; }
    public void setVetCertified(boolean v) { this.vetCertified = v; }
    public boolean isMeaslesFree() { return measlesFree; }
    public void setMeaslesFree(boolean v) { this.measlesFree = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public String getNotes() { return notes; }
    public void setNotes(String v) { this.notes = v; }
    public Timestamp getCheckedAt() { return checkedAt; }
    public void setCheckedAt(Timestamp v) { this.checkedAt = v; }
    public java.sql.Date getExpiresAt() { return expiresAt; }
    public void setExpiresAt(java.sql.Date v) { this.expiresAt = v; }
    public String getEarTag() { return earTag; }
    public void setEarTag(String v) { this.earTag = v; }
    public String getFarmerName() { return farmerName; }
    public void setFarmerName(String v) { this.farmerName = v; }
    public String getVetName() { return vetName; }
    public void setVetName(String v) { this.vetName = v; }
}
