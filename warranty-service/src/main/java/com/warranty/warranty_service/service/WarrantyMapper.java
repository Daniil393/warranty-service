package com.warranty.warranty_service.service;

import com.warranty.contracts.domain.Product;
import com.warranty.contracts.domain.WarrantyRule;
import com.warranty.warranty_service.persistence.ProductEntity;
import com.warranty.warranty_service.persistence.WarrantyRuleEntity;

public final class WarrantyMapper {
    private WarrantyMapper() {
    }

    public static WarrantyRule toDto(WarrantyRuleEntity entity) {
        if (entity == null) return null;
        WarrantyRule dto = new WarrantyRule(entity.getModelCategory(), entity.getWarrantyMonths(), entity.getExcludedIssues());
        dto.setId(entity.getId());
        return dto;
    }

    public static Product toDto(ProductEntity entity) {
        Product dto = new Product();
        dto.setId(entity.getId());
        dto.setCustomerId(entity.getCustomerId());
        dto.setRegisteredBy(entity.getRegisteredBy());
        dto.setWarrantyRule(toDto(entity.getWarrantyRule()));
        dto.setModel(entity.getModel());
        dto.setSerialNumber(entity.getSerialNumber());
        dto.setPurchaseDate(entity.getPurchaseDate());
        dto.setPurchasePlace(entity.getPurchasePlace());
        dto.setWarrantyMonths(entity.getWarrantyMonths());
        dto.setVerified(entity.isVerified());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}
