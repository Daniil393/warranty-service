package com.warranty.contracts.domain;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public class Product {
    private UUID id;
    private String registeredBy;

    public String getRegisteredBy() { return registeredBy; }
    public void setRegisteredBy(String value) { registeredBy = value; }

    private UUID customerId;
    private Customer customer;
    private UUID warrantyRuleId;
    private WarrantyRule warrantyRule;
    @NotBlank(message = "Укажите модель")
    @Size(max = 255)
    private String model;
    @NotBlank(message = "Укажите серийный номер")
    @Size(max = 100)
    private String serialNumber;
    @NotNull(message = "Укажите дату покупки")
    @PastOrPresent(message = "Дата покупки не может быть в будущем")
    private LocalDate purchaseDate;
    @Size(max = 255)
    private String purchasePlace;
    @NotNull
    @Min(1)
    private Integer warrantyMonths;
    private boolean verified;
    private LocalDateTime createdAt;

    public Product() {
    }

    public LocalDate getWarrantyEndDate() {
        return purchaseDate == null || warrantyMonths == null ? null : purchaseDate.plusMonths(warrantyMonths);
    }

    public boolean isWarrantyActive() {
        LocalDate endDate = getWarrantyEndDate();
        return endDate != null && !LocalDate.now().isAfter(endDate);
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) {
        this.customer = customer;
        this.customerId = customer == null ? null : customer.getId();
    }
    public UUID getWarrantyRuleId() { return warrantyRuleId; }
    public void setWarrantyRuleId(UUID warrantyRuleId) { this.warrantyRuleId = warrantyRuleId; }
    public WarrantyRule getWarrantyRule() { return warrantyRule; }
    public void setWarrantyRule(WarrantyRule warrantyRule) {
        this.warrantyRule = warrantyRule;
        this.warrantyRuleId = warrantyRule == null ? null : warrantyRule.getId();
    }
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
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
