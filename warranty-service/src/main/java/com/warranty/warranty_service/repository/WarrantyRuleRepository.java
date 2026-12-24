package com.warranty.warranty_service.repository;

import com.warranty.warranty_service.persistence.WarrantyRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WarrantyRuleRepository extends JpaRepository<WarrantyRuleEntity, UUID> {
    List<WarrantyRuleEntity> findAllByOrderByModelCategoryAsc();
    Optional<WarrantyRuleEntity> findByModelCategoryIgnoreCase(String modelCategory);
}
