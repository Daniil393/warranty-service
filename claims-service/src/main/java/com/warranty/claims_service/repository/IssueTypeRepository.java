package com.warranty.claims_service.repository;

import com.warranty.claims_service.persistence.IssueTypeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IssueTypeRepository extends JpaRepository<IssueTypeEntity, UUID> {
    List<IssueTypeEntity> findAllByOrderByNameAsc();
    List<IssueTypeEntity> findByActiveTrueOrderByNameAsc();
    Optional<IssueTypeEntity> findByNameIgnoreCase(String name);
}
