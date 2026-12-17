package com.campus.lostfound.model;

import com.campus.lostfound.model.Enums.ItemStatus;
import com.campus.lostfound.model.Enums.ReportType;

/**
 * Represents a Lost or Found item listing on campus.
 */
public class Item {
    private String id;
    private ReportType reportType;
    private String title;
    private String category;
    private String location;
    private String eventDate;
    private String description;
    private String distinguishingMarks;
    private ItemStatus status;
    private String reporterId;
    private String imageId;
    private String qrTagCode; // Extensible hook for QR-based found reporting
    private String createdAt;
    private String updatedAt;

    public Item() {}

    public Item(String id, ReportType reportType, String title, String category, String location,
                String eventDate, String description, String distinguishingMarks,
                ItemStatus status, String reporterId, String imageId, String qrTagCode,
                String createdAt, String updatedAt) {
        this.id = id;
        this.reportType = reportType;
        this.title = title;
        this.category = category;
        this.location = location;
        this.eventDate = eventDate;
        this.description = description;
        this.distinguishingMarks = distinguishingMarks;
        this.status = status;
        this.reporterId = reporterId;
        this.imageId = imageId;
        this.qrTagCode = qrTagCode;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public ReportType getReportType() { return reportType; }
    public void setReportType(ReportType reportType) { this.reportType = reportType; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getEventDate() { return eventDate; }
    public void setEventDate(String eventDate) { this.eventDate = eventDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getDistinguishingMarks() { return distinguishingMarks; }
    public void setDistinguishingMarks(String distinguishingMarks) { this.distinguishingMarks = distinguishingMarks; }

    public ItemStatus getStatus() { return status; }
    public void setStatus(ItemStatus status) { this.status = status; }

    public String getReporterId() { return reporterId; }
    public void setReporterId(String reporterId) { this.reporterId = reporterId; }

    public String getImageId() { return imageId; }
    public void setImageId(String imageId) { this.imageId = imageId; }

    public String getQrTagCode() { return qrTagCode; }
    public void setQrTagCode(String qrTagCode) { this.qrTagCode = qrTagCode; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
