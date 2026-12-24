package com.warranty.document_service.repository;

import com.warranty.document_service.persistence.DocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<DocumentEntity, UUID> {
    List<DocumentEntity> findByProductIdInOrClaimIdInOrderByUploadedAtDesc(List<UUID> products, List<UUID> claims);
    List<DocumentEntity> findByClaimIdOrderByUploadedAtDesc(UUID claimId);
    List<DocumentEntity> findByProductIdOrderByUploadedAtDesc(UUID productId);
}
