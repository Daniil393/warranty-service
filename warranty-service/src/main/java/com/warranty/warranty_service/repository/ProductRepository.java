package com.warranty.warranty_service.repository;

import com.warranty.warranty_service.persistence.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<ProductEntity, UUID> {
    List<ProductEntity> findAllByOrderByCreatedAtDesc();
    List<ProductEntity> findByCustomerIdOrderByModelAsc(UUID customerId);
    Optional<ProductEntity> findBySerialNumberIgnoreCase(String serialNumber);
    boolean existsByCustomerId(UUID customerId);
}
