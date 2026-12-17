package com.campus.lostfound.model;

/**
 * Represents metadata for an uploaded or seeded item photograph.
 */
public class ItemImage {
    private String id;
    private String itemId;
    private String fileName;
    private String filePath;
    private String mimeType;
    private long fileSize;
    private String uploadedBy;
    private String createdAt;

    public ItemImage() {}

    public ItemImage(String id, String itemId, String fileName, String filePath,
                     String mimeType, long fileSize, String uploadedBy, String createdAt) {
        this.id = id;
        this.itemId = itemId;
        this.fileName = fileName;
        this.filePath = filePath;
        this.mimeType = mimeType;
        this.fileSize = fileSize;
        this.uploadedBy = uploadedBy;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }

    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }

    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
