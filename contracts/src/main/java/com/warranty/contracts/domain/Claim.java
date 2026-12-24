package com.warranty.contracts.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

public class Claim {
    private UUID assignedEngineerId;

    public UUID getAssignedEngineerId() { return assignedEngineerId; }
    public void setAssignedEngineerId(UUID value) { assignedEngineerId = value; }

    private java.util.List<ClaimStatus> allowedTransitions = java.util.List.of();

    public java.util.List<ClaimStatus> getAllowedTransitions() { return allowedTransitions; }
    public void setAllowedTransitions(java.util.List<ClaimStatus> values) { allowedTransitions = values; }

    private UUID id;
    private UUID productId;
    private Product product;
    private UUID customerId;
    private Customer customer;
    private ClaimStatus status = ClaimStatus.NEW;
    @NotBlank(message = "Выберите тип неисправности")
    @Size(max = 100)
    private String issueType;
    @Size(max = 2000)
    private String description;
    private boolean warranty;
    @Size(max = 500)
    private String warrantyReason;
    private LocalDateTime createdAt;
    private LocalDateTime statusChangedAt;
    public LocalDateTime getStatusChangedAt() { return statusChangedAt == null ? createdAt : statusChangedAt; }
    public void setStatusChangedAt(LocalDateTime value) { statusChangedAt = value; }
    private LocalDateTime closedAt;

    public Claim() {
    }

    private LocalDateTime dueAt;
    private boolean overdue;

    public LocalDateTime getDueAt() { return dueAt; }
    public void setDueAt(LocalDateTime value) { dueAt = value; }
    public boolean isOverdue() { return overdue; }
    public void setOverdue(boolean value) { overdue = value; }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) {
        this.product = product;
        this.productId = product == null ? null : product.getId();
    }
    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) {
        this.customer = customer;
        this.customerId = customer == null ? null : customer.getId();
    }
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
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
}
