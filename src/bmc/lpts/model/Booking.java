package bmc.lpts.model;
import java.sql.Date;

public class Booking {
    private int bookingId, farmerId, cattleCount;
    private Date bookingDate, slaughterDate;
    private String hub, status, notes, farmerName;

    public int getBookingId() { return bookingId; }
    public void setBookingId(int v) { this.bookingId = v; }
    public int getFarmerId() { return farmerId; }
    public void setFarmerId(int v) { this.farmerId = v; }
    public int getCattleCount() { return cattleCount; }
    public void setCattleCount(int v) { this.cattleCount = v; }
    public Date getBookingDate() { return bookingDate; }
    public void setBookingDate(Date v) { this.bookingDate = v; }
    public Date getSlaughterDate() { return slaughterDate; }
    public void setSlaughterDate(Date v) { this.slaughterDate = v; }
    public String getHub() { return hub; }
    public void setHub(String v) { this.hub = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public String getNotes() { return notes; }
    public void setNotes(String v) { this.notes = v; }
    public String getFarmerName() { return farmerName; }
    public void setFarmerName(String v) { this.farmerName = v; }

    @Override public String toString() {
        return "#" + bookingId + " - " + (farmerName == null ? "" : farmerName)
             + " (" + hub + " " + slaughterDate + ", " + cattleCount + " cattle, " + status + ")";
    }
}
