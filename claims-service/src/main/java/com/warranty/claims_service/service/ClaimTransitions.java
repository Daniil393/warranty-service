package com.warranty.claims_service.service;

import com.warranty.contracts.domain.ClaimStatus;
import java.util.List;
import static com.warranty.contracts.domain.ClaimStatus.*;

final class ClaimTransitions {
    private ClaimTransitions() {}

    static List<ClaimStatus> from(ClaimStatus status) {
        return switch (status) {
            case NEW -> List.of(CHECKING, CANCELLED);
            case CHECKING -> List.of(DIAGNOSTICS, REJECTED, CANCELLED);
            case DIAGNOSTICS -> List.of(REPAIR);
            case REPAIR -> List.of(TESTING);
            case TESTING -> List.of(READY, REPAIR);
            case READY -> List.of(CLOSED);
            default -> List.of();
        };
    }

    static boolean allows(ClaimStatus source, ClaimStatus target) {
        return target != null && from(source).contains(target);
    }
}
