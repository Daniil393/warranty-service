package com.warranty.customer_service.service;

import com.warranty.customer_service.persistence.CustomerEntity;
import com.warranty.contracts.domain.Customer;

public final class CustomerMapper {
    private CustomerMapper() {
    }

    public static Customer toDto(CustomerEntity entity) {
        if (entity == null) return null;
        Customer dto = new Customer(entity.getFullName(), entity.getPhone(), entity.getEmail());
        dto.setId(entity.getId());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    public static CustomerEntity toEntity(Customer dto) {
        CustomerEntity entity = new CustomerEntity();
        entity.setFullName(dto.getFullName());
        entity.setPhone(dto.getPhone());
        entity.setEmail(dto.getEmail());
        return entity;
    }
}
