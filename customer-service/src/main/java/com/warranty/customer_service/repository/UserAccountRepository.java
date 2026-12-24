package com.warranty.customer_service.repository;

import com.warranty.customer_service.persistence.UserAccountEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends JpaRepository<UserAccountEntity, UUID> {
    Optional<UserAccountEntity> findByUsernameIgnoreCase(String username);
    Optional<UserAccountEntity> findByCustomer_EmailIgnoreCase(String email);
    boolean existsByCustomerId(UUID customerId);
    boolean existsByEngineerId(UUID engineerId);
}
