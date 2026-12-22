package bmc.lpts.model;

import java.sql.Timestamp;

public class VetAssignment {
    private int assignmentId, vetId, farmerId;
    private Timestamp assignedAt;
    private String vetName, farmerName;

    public int getAssignmentId() { return assignmentId; }
    public void setAssignmentId(int v) { this.assignmentId = v; }
    public int getVetId() { return vetId; }
    public void setVetId(int v) { this.vetId = v; }
    public int getFarmerId() { return farmerId; }
    public void setFarmerId(int v) { this.farmerId = v; }
    public Timestamp getAssignedAt() { return assignedAt; }
    public void setAssignedAt(Timestamp v) { this.assignedAt = v; }
    public String getVetName() { return vetName; }
    public void setVetName(String v) { this.vetName = v; }
    public String getFarmerName() { return farmerName; }
    public void setFarmerName(String v) { this.farmerName = v; }
}
