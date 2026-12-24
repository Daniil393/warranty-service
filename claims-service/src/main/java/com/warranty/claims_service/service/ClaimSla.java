package com.warranty.claims_service.service;

import com.warranty.contracts.domain.Claim;
import java.time.Duration;
import java.time.LocalDateTime;

final class ClaimSla {
    private ClaimSla() {}

    static Duration processingTime(Claim claim, LocalDateTime now) {
        return Duration.between(claim.getCreatedAt(), claim.getClosedAt() == null ? now : claim.getClosedAt());
    }

    static boolean exceeded(Claim claim, int hours, LocalDateTime now) {
        return processingTime(claim, now).compareTo(Duration.ofHours(hours)) > 0;
    }
}
