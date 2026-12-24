package com.warranty.repair_service.service;

import com.warranty.repair_service.persistence.EngineerEntity;
import com.warranty.repair_service.persistence.PartOrderEntity;
import com.warranty.repair_service.persistence.RepairCaseEntity;
import com.warranty.contracts.domain.Engineer;
import com.warranty.contracts.domain.PartOrder;
import com.warranty.contracts.domain.RepairCase;

public final class RepairMapper {
    private RepairMapper() {
    }

    public static Engineer toDto(EngineerEntity entity) {
        if (entity == null) return null;
        Engineer dto = new Engineer(entity.getFullName(), entity.getServiceCenter(), entity.getSpecialization());
        dto.setId(entity.getId());
        dto.setUserId(entity.getUserId());
        return dto;
    }

    public static RepairCase toDto(RepairCaseEntity entity) {
        if (entity == null) return null;
        RepairCase dto = new RepairCase();
        dto.setId(entity.getId());
        dto.setClaimId(entity.getClaimId());
        dto.setEngineer(toDto(entity.getEngineer()));
        dto.setDiagnosis(entity.getDiagnosis());
        dto.setWorkPerformed(entity.getWorkPerformed());
        dto.setResult(entity.getResult());
        dto.setCost(entity.getCost());
        dto.setStartedAt(entity.getStartedAt());
        dto.setFinishedAt(entity.getFinishedAt());
        return dto;
    }

    public static PartOrder toDto(PartOrderEntity entity) {
        PartOrder dto = new PartOrder();
        dto.setId(entity.getId());
        dto.setRepairCaseId(entity.getRepairCase().getId());
        dto.setPartName(entity.getPartName());
        dto.setSupplier(entity.getSupplier());
        dto.setStatus(entity.getStatus());
        dto.setAllowedTransitions(PartTransitions.from(entity.getStatus()));
        dto.setOrderedAt(entity.getOrderedAt());
        dto.setExpectedDate(entity.getExpectedDate());
        dto.setCost(entity.getCost());
        return dto;
    }
}
