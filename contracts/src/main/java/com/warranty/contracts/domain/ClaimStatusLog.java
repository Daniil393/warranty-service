package com.warranty.contracts.domain;

import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

public class ClaimStatusLog {
    private UUID id;
    private UUID claimId;
    private Claim claim;
    private ClaimStatus oldStatus;
    private ClaimStatus newStatus;
    private String changedBy;
    private LocalDateTime changedAt;
    @Size(max = 1000)
    private String comment;

    public ClaimStatusLog() {
    }

    public ClaimStatusLog(Claim claim, ClaimStatus oldStatus, ClaimStatus newStatus, String changedBy, String comment) {
        setClaim(claim);
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.changedBy = changedBy;
        this.comment = comment;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getClaimId() { return claimId; }
    public void setClaimId(UUID claimId) { this.claimId = claimId; }
    public Claim getClaim() { return claim; }
    public void setClaim(Claim claim) {
        this.claim = claim;
        this.claimId = claim == null ? null : claim.getId();
    }
    public ClaimStatus getOldStatus() { return oldStatus; }
    public void setOldStatus(ClaimStatus oldStatus) { this.oldStatus = oldStatus; }
    public ClaimStatus getNewStatus() { return newStatus; }
    public void setNewStatus(ClaimStatus newStatus) { this.newStatus = newStatus; }
    public String getChangedBy() { return changedBy; }
    public void setChangedBy(String changedBy) { this.changedBy = changedBy; }
    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
