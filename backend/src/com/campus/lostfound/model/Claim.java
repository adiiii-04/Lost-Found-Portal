package com.campus.lostfound.model;

import com.campus.lostfound.model.Enums.ClaimStatus;

/**
 * Represents a claim request submitted for an item, along with verification & handover details.
 */
public class Claim {
    private String id;
    private String itemId;
    private String claimantId;
    private String proofDetails;
    private String contactNote;
    private ClaimStatus claimStatus;
    private String handoverNotes;
    private String verifiedBy;
    private String createdAt;
    private String updatedAt;

    public Claim() {}

    public Claim(String id, String itemId, String claimantId, String proofDetails,
                 String contactNote, ClaimStatus claimStatus, String handoverNotes,
                 String verifiedBy, String createdAt, String updatedAt) {
        this.id = id;
        this.itemId = itemId;
        this.claimantId = claimantId;
        this.proofDetails = proofDetails;
        this.contactNote = contactNote;
        this.claimStatus = claimStatus;
        this.handoverNotes = handoverNotes;
        this.verifiedBy = verifiedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getClaimantId() { return claimantId; }
    public void setClaimantId(String claimantId) { this.claimantId = claimantId; }

    public String getProofDetails() { return proofDetails; }
    public void setProofDetails(String proofDetails) { this.proofDetails = proofDetails; }

    public String getContactNote() { return contactNote; }
    public void setContactNote(String contactNote) { this.contactNote = contactNote; }

    public ClaimStatus getClaimStatus() { return claimStatus; }
    public void setClaimStatus(ClaimStatus claimStatus) { this.claimStatus = claimStatus; }

    public String getHandoverNotes() { return handoverNotes; }
    public void setHandoverNotes(String handoverNotes) { this.handoverNotes = handoverNotes; }

    public String getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(String verifiedBy) { this.verifiedBy = verifiedBy; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
