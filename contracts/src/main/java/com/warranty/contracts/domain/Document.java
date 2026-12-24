package com.warranty.contracts.domain;

import java.time.LocalDateTime;
import java.util.UUID;

public class Document {
    private UUID id;
    private UUID claimId;
    private Claim claim;
    private UUID productId;
    private Product product;
    private DocumentType type;
    private String originalFileName;
    private String storedName;
    private String uploadedBy;
    private LocalDateTime uploadedAt;
    private long fileSize;
    private String mimeType;

    public Document() {
    }

    public String getFileUrl() {
        return id == null ? null : "/documents/" + id + "/download";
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
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) {
        this.product = product;
        this.productId = product == null ? null : product.getId();
    }
    public DocumentType getType() { return type; }
    public void setType(DocumentType type) { this.type = type; }
    public String getOriginalFileName() { return originalFileName; }
    public void setOriginalFileName(String originalFileName) { this.originalFileName = originalFileName; }
    public String getStoredName() { return storedName; }
    public void setStoredName(String storedName) { this.storedName = storedName; }
    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
}
