package com.warranty.customer_service.repository;

import com.warranty.customer_service.persistence.CustomerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<CustomerEntity, UUID> {
    List<CustomerEntity> findAllByOrderByFullNameAsc();
    // Учитываем форматирование в карточках, сохранённых до нормализации номеров.
    @Query("""
            select c from CustomerEntity c
            where replace(replace(replace(replace(c.phone, ' ', ''), '-', ''), '(', ''), ')', '') = :phone
            order by c.createdAt, c.id
            """)
    List<CustomerEntity> findByNormalizedPhone(String phone);
    Optional<CustomerEntity> findByEmailIgnoreCase(String email);
}
