package com.warranty.contracts.domain;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public class PartOrder {
    private java.util.List<PartStatus> allowedTransitions = java.util.List.of();

    public java.util.List<PartStatus> getAllowedTransitions() { return allowedTransitions; }
    public void setAllowedTransitions(java.util.List<PartStatus> values) { allowedTransitions = values; }

    private UUID id;
    private UUID repairCaseId;
    private RepairCase repairCase;
    @NotBlank(message = "Укажите наименование детали")
    @Size(max = 255)
    private String partName;
    @NotBlank(message = "Укажите поставщика")
    @Size(max = 255)
    private String supplier;
    private PartStatus status = PartStatus.ORDERED;
    private LocalDateTime orderedAt;
    private LocalDate expectedDate;
    @DecimalMin(value = "0.0", message = "Стоимость не может быть отрицательной")
    private BigDecimal cost = BigDecimal.ZERO;

    public PartOrder() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getRepairCaseId() { return repairCaseId; }
    public void setRepairCaseId(UUID repairCaseId) { this.repairCaseId = repairCaseId; }
    public RepairCase getRepairCase() { return repairCase; }
    public void setRepairCase(RepairCase repairCase) {
        this.repairCase = repairCase;
        this.repairCaseId = repairCase == null ? null : repairCase.getId();
    }
    public String getPartName() { return partName; }
    public void setPartName(String partName) { this.partName = partName; }
    public String getSupplier() { return supplier; }
    public void setSupplier(String supplier) { this.supplier = supplier; }
    public PartStatus getStatus() { return status; }
    public void setStatus(PartStatus status) { this.status = status; }
    public LocalDateTime getOrderedAt() { return orderedAt; }
    public void setOrderedAt(LocalDateTime orderedAt) { this.orderedAt = orderedAt; }
    public LocalDate getExpectedDate() { return expectedDate; }
    public void setExpectedDate(LocalDate expectedDate) { this.expectedDate = expectedDate; }
    public BigDecimal getCost() { return cost; }
    public void setCost(BigDecimal cost) { this.cost = cost; }
}
