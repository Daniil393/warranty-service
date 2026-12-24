package com.warranty.contracts.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ReportData(
        LocalDate from,
        LocalDate to,
        int slaHours,
        List<SlaRow> slaRows,
        long slaMetCount,
        double slaPercent,
        double averageClosedHours,
        List<ExpenseRow> expenseRows,
        BigDecimal totalWork,
        BigDecimal totalParts,
        BigDecimal averageExpenses,
        List<FailureRow> failureRows,
        long totalWarrantyClaims,
        double topFiveShare
) {
    public BigDecimal getTotalExpenses() {
        return totalWork.add(totalParts);
    }

    public record SlaRow(UUID claimId, LocalDateTime createdAt, String status, String serviceCenter,
                         String engineer, double actualHours, boolean met) {
    }

    public record ExpenseRow(UUID claimId, LocalDateTime closedAt, String model, String serviceCenter,
                             String result, BigDecimal workCost, BigDecimal partsCost) {
        public BigDecimal getTotalCost() {
            return workCost.add(partsCost);
        }
    }

    public record FailureRow(int rank, String issueType, String model, long count, double share, long rejected) {
    }
}
