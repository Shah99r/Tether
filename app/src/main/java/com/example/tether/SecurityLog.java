package com.example.tether;

public class SecurityLog {
    private long id;
    private String eventType;
    private String severity; // "INFO", "WARNING", "CRITICAL"
    private String details;
    private String locationLink;
    private String photoPath;
    private long timestamp;

    public SecurityLog(long id, String eventType, String severity, String details, String locationLink, String photoPath, long timestamp) {
        this.id = id;
        this.eventType = eventType;
        this.severity = severity;
        this.details = details;
        this.locationLink = locationLink;
        this.photoPath = photoPath;
        this.timestamp = timestamp;
    }

    public long getId() { return id; }
    public String getEventType() { return eventType; }
    public String getSeverity() { return severity; }
    public String getDetails() { return details; }
    public String getLocationLink() { return locationLink; }
    public String getPhotoPath() { return photoPath; }
    public long getTimestamp() { return timestamp; }
}
