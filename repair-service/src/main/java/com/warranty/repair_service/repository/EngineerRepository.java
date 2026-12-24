package com.warranty.repair_service.repository;

import com.warranty.repair_service.persistence.EngineerEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EngineerRepository extends JpaRepository<EngineerEntity, UUID> {
    List<EngineerEntity> findAllByOrderByFullNameAsc();
    List<EngineerEntity> findByUserId(UUID userId);
    List<EngineerEntity> findByFullNameAndServiceCenter(String fullName, String serviceCenter);
}
