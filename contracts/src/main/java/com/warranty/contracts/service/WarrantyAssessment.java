package com.warranty.contracts.service;

import java.time.LocalDate;
import java.util.UUID;

public record WarrantyAssessment(
        UUID productId,
        String model,
        String serialNumber,
        boolean active,
        boolean verified,
        LocalDate endDate,
        String message,
        boolean warranty,
        String reason
) {
    public WarrantyAssessment(UUID productId, String model, String serialNumber, boolean active,
                              boolean verified, LocalDate endDate, String message) {
        this(productId, model, serialNumber, active, verified, endDate, message, active, message);
    }
}
