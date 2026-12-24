package com.warranty.claims_service.service;

import com.warranty.claims_service.persistence.ClaimEntity;
import com.warranty.claims_service.persistence.ClaimStatusLogEntity;
import com.warranty.claims_service.persistence.IssueTypeEntity;
import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatusLog;
import com.warranty.contracts.domain.IssueType;

public final class ClaimMapper {
    private ClaimMapper() {
    }

    public static Claim toDto(ClaimEntity entity) {
        Claim dto = new Claim();
        dto.setAssignedEngineerId(entity.getAssignedEngineerId());
        dto.setId(entity.getId());
        dto.setProductId(entity.getProductId());
        dto.setCustomerId(entity.getCustomerId());
        dto.setStatus(entity.getStatus());
        dto.setAllowedTransitions(ClaimTransitions.from(entity.getStatus()));
        dto.setIssueType(entity.getIssueType());
        dto.setDescription(entity.getDescription());
        dto.setWarranty(entity.isWarranty());
        dto.setWarrantyReason(entity.getWarrantyReason());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setClosedAt(entity.getClosedAt());
        return dto;
    }

    public static ClaimStatusLog toDto(ClaimStatusLogEntity entity) {
        ClaimStatusLog dto = new ClaimStatusLog();
        dto.setId(entity.getId());
        dto.setClaimId(entity.getClaim().getId());
        dto.setOldStatus(entity.getOldStatus());
        dto.setNewStatus(entity.getNewStatus());
        dto.setChangedBy(entity.getChangedBy());
        dto.setChangedAt(entity.getChangedAt());
        dto.setComment(entity.getComment());
        return dto;
    }

    public static IssueType toDto(IssueTypeEntity entity) {
        IssueType dto = new IssueType(entity.getName(), entity.getDescription());
        dto.setId(entity.getId());
        dto.setActive(entity.isActive());
        return dto;
    }
}
