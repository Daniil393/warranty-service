package com.warranty.warranty_service.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "products")
public class ProductEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(updatable = false)
    private String registeredBy;

    public String getRegisteredBy() { return registeredBy; }
    public void setRegisteredBy(String value) { registeredBy = value; }

    @Column(nullable = false)
    private UUID customerId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn
    private WarrantyRuleEntity warrantyRule;
    @Column(nullable = false)
    private String model;
    @Column(nullable = false, unique = true, length = 100)
    private String serialNumber;
    @Column(nullable = false)
    private LocalDate purchaseDate;
    private String purchasePlace;
    @Column(nullable = false)
    private Integer warrantyMonths;
    @Column(nullable = false)
    private boolean verified;
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
    public WarrantyRuleEntity getWarrantyRule() { return warrantyRule; }
    public void setWarrantyRule(WarrantyRuleEntity warrantyRule) { this.warrantyRule = warrantyRule; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }
    public String getPurchasePlace() { return purchasePlace; }
    public void setPurchasePlace(String purchasePlace) { this.purchasePlace = purchasePlace; }
    public Integer getWarrantyMonths() { return warrantyMonths; }
    public void setWarrantyMonths(Integer warrantyMonths) { this.warrantyMonths = warrantyMonths; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
