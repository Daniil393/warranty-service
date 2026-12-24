package com.warranty.claims_service.persistence;

import com.warranty.contracts.domain.ClaimStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "claim_status_logs")
public class ClaimStatusLogEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false)
    private ClaimEntity claim;
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private ClaimStatus oldStatus;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ClaimStatus newStatus;
    @Column(nullable = false)
    private String changedBy;
    @Column(nullable = false, updatable = false)
    private LocalDateTime changedAt;
    @Column(length = 1000)
    private String comment;

    @PrePersist
    void onCreate() {
        if (changedAt == null) changedAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public ClaimEntity getClaim() { return claim; }
    public void setClaim(ClaimEntity claim) { this.claim = claim; }
    public ClaimStatus getOldStatus() { return oldStatus; }
    public void setOldStatus(ClaimStatus oldStatus) { this.oldStatus = oldStatus; }
    public ClaimStatus getNewStatus() { return newStatus; }
    public void setNewStatus(ClaimStatus newStatus) { this.newStatus = newStatus; }
    public String getChangedBy() { return changedBy; }
    public void setChangedBy(String changedBy) { this.changedBy = changedBy; }
    public LocalDateTime getChangedAt() { return changedAt; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
