package com.warranty.claims_service.persistence;

import com.warranty.contracts.domain.ClaimStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "claims")
public class ClaimEntity {
    private UUID assignedEngineerId;

    public UUID getAssignedEngineerId() { return assignedEngineerId; }
    public void setAssignedEngineerId(UUID value) { assignedEngineerId = value; }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false)
    private UUID productId;
    @Column(nullable = false)
    private UUID customerId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ClaimStatus status = ClaimStatus.NEW;
    @Column(nullable = false, length = 100)
    private String issueType;
    @Column(length = 2000)
    private String description;
    @Column(nullable = false)
    private boolean warranty;
    @Column(length = 500)
    private String warrantyReason;
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    private LocalDateTime closedAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
    public ClaimStatus getStatus() { return status; }
    public void setStatus(ClaimStatus status) { this.status = status; }
    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isWarranty() { return warranty; }
    public void setWarranty(boolean warranty) { this.warranty = warranty; }
    public String getWarrantyReason() { return warrantyReason; }
    public void setWarrantyReason(String warrantyReason) { this.warrantyReason = warrantyReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
}
