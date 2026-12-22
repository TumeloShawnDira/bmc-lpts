package bmc.lpts.model;

import java.sql.Timestamp;

public class Notification {
    private int notificationId, userId;
    private String channel;     // EMAIL or SMS
    private String recipient;   // email address or phone number
    private String subject;
    private String message;
    private String status;      // SENT, FAILED, QUEUED
    private Timestamp createdAt;
    private String userName;    // populated by joins for display

    public int getNotificationId() { return notificationId; }
    public void setNotificationId(int v) { this.notificationId = v; }
    public int getUserId() { return userId; }
    public void setUserId(int v) { this.userId = v; }
    public String getChannel() { return channel; }
    public void setChannel(String v) { this.channel = v; }
    public String getRecipient() { return recipient; }
    public void setRecipient(String v) { this.recipient = v; }
    public String getSubject() { return subject; }
    public void setSubject(String v) { this.subject = v; }
    public String getMessage() { return message; }
    public void setMessage(String v) { this.message = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp v) { this.createdAt = v; }
    public String getUserName() { return userName; }
    public void setUserName(String v) { this.userName = v; }
}
