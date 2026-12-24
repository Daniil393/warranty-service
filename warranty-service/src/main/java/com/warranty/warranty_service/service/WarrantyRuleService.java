package com.warranty.warranty_service.service;
import com.warranty.contracts.service.NotFoundException;
import com.warranty.contracts.service.BusinessException;

import com.warranty.support.service.AuditService;

import com.warranty.contracts.domain.WarrantyRule;
import com.warranty.warranty_service.persistence.WarrantyRuleEntity;
import com.warranty.warranty_service.repository.ProductRepository;
import com.warranty.warranty_service.repository.WarrantyRuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class WarrantyRuleService {
    private final WarrantyRuleRepository ruleRepository;
    private final ProductRepository productRepository;
    private final AuditService auditService;

    public WarrantyRuleService(WarrantyRuleRepository ruleRepository, ProductRepository productRepository,
                               AuditService auditService) {
        this.ruleRepository = ruleRepository;
        this.productRepository = productRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<WarrantyRule> list() {
        return ruleRepository.findAllByOrderByModelCategoryAsc().stream().map(WarrantyMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public WarrantyRule get(UUID id) {
        return WarrantyMapper.toDto(entity(id));
    }

    @Transactional
    public WarrantyRule create(WarrantyRule data) {
        WarrantyRuleEntity entity = new WarrantyRuleEntity();
        copy(data, entity);
        normalize(entity);
        checkUnique(entity, null);
        WarrantyRule saved = WarrantyMapper.toDto(ruleRepository.save(entity));
        auditService.info("Warranty", "CREATE", "WarrantyRule", saved.getId(), "Добавлено правило гарантии");
        return saved;
    }

    @Transactional
    public WarrantyRule update(UUID id, WarrantyRule data) {
        WarrantyRuleEntity rule = entity(id);
        String oldValue = rule.getWarrantyMonths() + "; " + rule.getExcludedIssues();
        copy(data, rule);
        normalize(rule);
        checkUnique(rule, id);
        WarrantyRule saved = WarrantyMapper.toDto(ruleRepository.save(rule));
        auditService.info("Warranty", "UPDATE", "WarrantyRule", id,
                "Было: " + oldValue + "; стало: " + saved.getWarrantyMonths() + "; " + saved.getExcludedIssues());
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        WarrantyRuleEntity rule = entity(id);
        boolean used = productRepository.findAll().stream()
                .anyMatch(product -> product.getWarrantyRule() != null && product.getWarrantyRule().getId().equals(id));
        if (used) throw new BusinessException("Правило используется в карточках товаров и не может быть удалено");
        ruleRepository.delete(rule);
        auditService.info("Warranty", "DELETE", "WarrantyRule", id, "Удалено правило гарантии");
    }

    private WarrantyRuleEntity entity(UUID id) {
        return ruleRepository.findById(id).orElseThrow(() -> new NotFoundException("Правило гарантии не найдено"));
    }

    private void copy(WarrantyRule data, WarrantyRuleEntity entity) {
        entity.setModelCategory(data.getModelCategory());
        entity.setWarrantyMonths(data.getWarrantyMonths());
        entity.setExcludedIssues(data.getExcludedIssues());
    }

    private void normalize(WarrantyRuleEntity rule) {
        rule.setModelCategory(rule.getModelCategory() == null ? null : rule.getModelCategory().trim());
        rule.setExcludedIssues(rule.getExcludedIssues() == null ? null : rule.getExcludedIssues().trim());
    }

    private void checkUnique(WarrantyRuleEntity data, UUID excludedId) {
        ruleRepository.findByModelCategoryIgnoreCase(data.getModelCategory()).ifPresent(existing -> {
            if (!existing.getId().equals(excludedId)) throw new BusinessException("Правило для такой категории уже существует");
        });
    }
}
