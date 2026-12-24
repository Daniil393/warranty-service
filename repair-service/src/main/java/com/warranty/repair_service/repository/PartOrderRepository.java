package com.warranty.repair_service.repository;

import com.warranty.repair_service.persistence.PartOrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import com.warranty.contracts.domain.PartStatus;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.UUID;

public interface PartOrderRepository extends JpaRepository<PartOrderEntity, UUID> {
    @Query("select distinct p.repairCase.id from PartOrderEntity p where p.status in ?1 and p.repairCase.id in ?2")
    java.util.Set<UUID> waitingIds(List<PartStatus> statuses, List<UUID> ids);

    List<PartOrderEntity> findByRepairCaseIdOrderByOrderedAtDesc(UUID repairCaseId);
}
