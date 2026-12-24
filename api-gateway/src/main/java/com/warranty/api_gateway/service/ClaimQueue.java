package com.warranty.api_gateway.service;

import com.warranty.contracts.domain.*;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ClaimQueue {
    private final RepairService repairs;

    public ClaimQueue(RepairService repairs) {
        this.repairs = repairs;
    }

    public Snapshot load(UserAccount account, List<Claim> claims) {
        Map<UUID,RepairCase> assignments = new HashMap<>();
        if (account.getRole() != Role.CUSTOMER && account.getRole() != Role.DEALER && !claims.isEmpty()) {
            UUID id = account.getRole() == Role.ENGINEER ? account.getEngineerId() : null;
            for (var repair : repairs.summary(id)) assignments.put(repair.getClaimId(), repair);
        }
        var now = LocalDateTime.now();
        var late = new HashSet<UUID>();
        for (var claim : claims) {
            if (claim.isOverdue()) late.add(claim.getId());
        }
        return new Snapshot(assignments,late,now.toLocalDate());
    }

    public static boolean matchesDay(Claim claim, LocalDate day, boolean completed) {
        if (!completed) return claim.getCreatedAt().toLocalDate().equals(day);
        if (claim.getStatus() != ClaimStatus.CLOSED) return false;
        var closedAt = claim.getClosedAt() != null ? claim.getClosedAt() : claim.getStatusChangedAt();
        return closedAt != null && closedAt.toLocalDate().equals(day);
    }

    public record Snapshot(Map<UUID,RepairCase> assignments, Set<UUID> late, LocalDate today) {
        public boolean matches(Claim c, String filter) {
            var status = c.getStatus();
            return switch (filter) {
                case "today" -> c.getCreatedAt().toLocalDate().equals(today);
                case "active" -> !status.isFinal();
                case "waiting" -> (status == ClaimStatus.DIAGNOSTICS || status == ClaimStatus.REPAIR)
                        && c.getAssignedEngineerId() == null && !assignments.containsKey(c.getId());
                case "assigned" -> (c.getAssignedEngineerId() != null || assignments.containsKey(c.getId())) && !status.isFinal();
                case "late" -> late.contains(c.getId());
                case "closed" -> status == ClaimStatus.CLOSED;
                case "ready" -> status == ClaimStatus.READY;
                case "review" -> status == ClaimStatus.CHECKING || status == ClaimStatus.NEW;
                case "repair" -> status == ClaimStatus.REPAIR;
                case "diagnostics" -> status == ClaimStatus.DIAGNOSTICS;
                case "other" -> status == ClaimStatus.CANCELLED || status == ClaimStatus.REJECTED;
                default -> true;
            };
        }
    }
}
