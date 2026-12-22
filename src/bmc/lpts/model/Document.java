package bmc.lpts.model;

import java.sql.Timestamp;

public class Document {
    private int     documentId;
    private int     farmerId;
    private Integer bookingId;
    private String  docType;     // MOVEMENT_PERMIT / FARMER_DECLARATION / POLICE_PERMIT / OTHER
    private String  fileName;
    private String  filePath;
    private String  notes;
    private Timestamp uploadedAt;
    private String  farmerName;  // for display

    public int getDocumentId() { return documentId; }
    public void setDocumentId(int v) { this.documentId = v; }
    public int getFarmerId() { return farmerId; }
    public void setFarmerId(int v) { this.farmerId = v; }
    public Integer getBookingId() { return bookingId; }
    public void setBookingId(Integer v) { this.bookingId = v; }
    public String getDocType() { return docType; }
    public void setDocType(String v) { this.docType = v; }
    public String getFileName() { return fileName; }
    public void setFileName(String v) { this.fileName = v; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String v) { this.filePath = v; }
    public String getNotes() { return notes; }
    public void setNotes(String v) { this.notes = v; }
    public Timestamp getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(Timestamp v) { this.uploadedAt = v; }
    public String getFarmerName() { return farmerName; }
    public void setFarmerName(String v) { this.farmerName = v; }
}
