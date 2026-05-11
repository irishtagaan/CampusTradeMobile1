package com.example.campustrade;

public class Notification {
    public String id;
    public String userId;    // Used for UID based notifications
    public String recipient; // Used for Email based notifications (Admin)
    public String title;
    public String body;      // Used for system notifications
    public String message;   // Used for Admin announcements
    public String type;
    public boolean read;
    public Object timestamp;
    
    // Extra metadata for Actions
    public String violatorEmail;
    public String reporterEmail;
    public String itemName;

    public Notification() {}

    public Notification(String userId, String recipient, String title, String body, String message, String type, boolean read, Object timestamp) {
        this.userId = userId;
        this.recipient = recipient;
        this.title = title;
        this.body = body;
        this.message = message;
        this.type = type;
        this.read = read;
        this.timestamp = timestamp;
    }
}
