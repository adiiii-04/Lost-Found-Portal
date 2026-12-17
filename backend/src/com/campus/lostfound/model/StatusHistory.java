package com.campus.lostfound.model;

/**
 * Audit record representing a status transition in an item's recovery lifecycle.
 */
public class StatusHistory {
    private String id;
    private String itemId;
    private String previousStatus;
    private String newStatus;
    private String changedBy;
    private String note;
    private String createdAt;

    public StatusHistory() {}

    public StatusHistory(String id, String itemId, String previousStatus, String newStatus,
                         String changedBy, String note, String createdAt) {
        this.id = id;
        this.itemId = itemId;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.changedBy = changedBy;
        this.note = note;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getPreviousStatus() { return previousStatus; }
    public void setPreviousStatus(String previousStatus) { this.previousStatus = previousStatus; }

    public String getNewStatus() { return newStatus; }
    public void setNewStatus(String newStatus) { this.newStatus = newStatus; }

    public String getChangedBy() { return changedBy; }
    public void setChangedBy(String changedBy) { this.changedBy = changedBy; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
