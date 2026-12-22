package bmc.lpts.model;

public class Livestock {
    private int livestockId, farmerId, ageMonths;
    private String earTag, breed, farmOrigin, vaccination, producerBrand, zonalBrand;
    private double weightKg;
    private boolean vetCertified;
    private Integer bookingId;

    // life-cycle: REGISTERED -> BOOKED -> DELIVERED -> SLAUGHTERED -> PAID (or CONDEMNED)
    private String lifecycleStatus;

    // joined for display
    private String farmerName;
    private String complianceStatus;  // COMPLIANT / NON_COMPLIANT / NOT_CHECKED

    public int getLivestockId() { return livestockId; }
    public void setLivestockId(int v) { this.livestockId = v; }
    public int getFarmerId() { return farmerId; }
    public void setFarmerId(int v) { this.farmerId = v; }
    public int getAgeMonths() { return ageMonths; }
    public void setAgeMonths(int v) { this.ageMonths = v; }
    public String getEarTag() { return earTag; }
    public void setEarTag(String v) { this.earTag = v; }
    public String getBreed() { return breed; }
    public void setBreed(String v) { this.breed = v; }
    public String getFarmOrigin() { return farmOrigin; }
    public void setFarmOrigin(String v) { this.farmOrigin = v; }
    public String getVaccination() { return vaccination; }
    public void setVaccination(String v) { this.vaccination = v; }
    public String getProducerBrand() { return producerBrand; }
    public void setProducerBrand(String v) { this.producerBrand = v; }
    public String getZonalBrand() { return zonalBrand; }
    public void setZonalBrand(String v) { this.zonalBrand = v; }
    public double getWeightKg() { return weightKg; }
    public void setWeightKg(double v) { this.weightKg = v; }
    public boolean isVetCertified() { return vetCertified; }
    public void setVetCertified(boolean v) { this.vetCertified = v; }
    public Integer getBookingId() { return bookingId; }
    public void setBookingId(Integer v) { this.bookingId = v; }
    public String getFarmerName() { return farmerName; }
    public void setFarmerName(String v) { this.farmerName = v; }
    public String getComplianceStatus() { return complianceStatus; }
    public void setComplianceStatus(String v) { this.complianceStatus = v; }
    public String getLifecycleStatus() { return lifecycleStatus; }
    public void setLifecycleStatus(String v) { this.lifecycleStatus = v; }
}
