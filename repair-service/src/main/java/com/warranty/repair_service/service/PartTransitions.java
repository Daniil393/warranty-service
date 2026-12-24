package com.warranty.repair_service.service;

import com.warranty.contracts.domain.PartStatus;
import java.util.List;
import static com.warranty.contracts.domain.PartStatus.*;

final class PartTransitions {
    private PartTransitions() {}

    static List<PartStatus> from(PartStatus status) {
        return switch (status) {
            case ORDERED -> List.of(IN_TRANSIT, CANCELLED);
            case IN_TRANSIT -> List.of(RECEIVED, CANCELLED);
            default -> List.of();
        };
    }

    static boolean allows(PartStatus source, PartStatus target) {
        return target != null && from(source).contains(target);
    }
}
