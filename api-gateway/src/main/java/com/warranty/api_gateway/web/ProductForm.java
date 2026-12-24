package com.warranty.api_gateway.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.UUID;

public class ProductForm {
    @NotNull(message = "Выберите клиента")
    private UUID customerId;
    private UUID warrantyRuleId;

    @NotBlank(message = "Укажите модель")
    @Size(max = 255)
    private String model;

    @NotBlank(message = "Укажите серийный номер")
    @Size(max = 100)
    private String serialNumber;

    @NotNull(message = "Укажите дату покупки")
    @PastOrPresent(message = "Дата покупки не может быть в будущем")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate purchaseDate;

    @Size(max = 255)
    private String purchasePlace;

    @Min(value = 1, message = "Срок должен быть не меньше 1 месяца")
    @Max(value = 120, message = "Срок не должен превышать 120 месяцев")
    private Integer warrantyMonths;

    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
    public UUID getWarrantyRuleId() { return warrantyRuleId; }
    public void setWarrantyRuleId(UUID warrantyRuleId) { this.warrantyRuleId = warrantyRuleId; }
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
}
