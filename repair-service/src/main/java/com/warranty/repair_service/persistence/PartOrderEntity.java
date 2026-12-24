package com.warranty.repair_service.persistence;

import com.warranty.contracts.domain.PartStatus;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "part_orders")
public class PartOrderEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false)
    private RepairCaseEntity repairCase;
    @Column(nullable = false)
    private String partName;
    @Column(nullable = false)
    private String supplier;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PartStatus status = PartStatus.ORDERED;
    @Column(nullable = false, updatable = false)
    private LocalDateTime orderedAt;
    private LocalDate expectedDate;
    @Column(precision = 14, scale = 2)
    private BigDecimal cost = BigDecimal.ZERO;

    @PrePersist
    void onCreate() {
        if (orderedAt == null) orderedAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public RepairCaseEntity getRepairCase() { return repairCase; }
    public void setRepairCase(RepairCaseEntity repairCase) { this.repairCase = repairCase; }
    public String getPartName() { return partName; }
    public void setPartName(String partName) { this.partName = partName; }
    public String getSupplier() { return supplier; }
    public void setSupplier(String supplier) { this.supplier = supplier; }
    public PartStatus getStatus() { return status; }
    public void setStatus(PartStatus status) { this.status = status; }
    public LocalDateTime getOrderedAt() { return orderedAt; }
    public LocalDate getExpectedDate() { return expectedDate; }
    public void setExpectedDate(LocalDate expectedDate) { this.expectedDate = expectedDate; }
    public BigDecimal getCost() { return cost; }
    public void setCost(BigDecimal cost) { this.cost = cost; }
}
