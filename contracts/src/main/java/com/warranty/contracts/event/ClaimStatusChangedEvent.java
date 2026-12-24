package com.warranty.contracts.event;

import com.warranty.contracts.domain.ClaimStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record ClaimStatusChangedEvent(
        UUID claimId,
        UUID customerId,
        ClaimStatus oldStatus,
        ClaimStatus newStatus,
        String productModel,
        String actor,
        String comment,
        LocalDateTime occurredAt,
        boolean deleted
) {
    public ClaimStatusChangedEvent(UUID claimId, UUID customerId, ClaimStatus oldStatus, ClaimStatus newStatus,
                                   String productModel, String actor, String comment, LocalDateTime occurredAt) {
        this(claimId, customerId, oldStatus, newStatus, productModel, actor, comment, occurredAt, false);
    }
}
