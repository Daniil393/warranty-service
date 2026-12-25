package com.warranty.warranty_service.service;
import com.warranty.contracts.service.WarrantyAssessment;
import com.warranty.contracts.service.NotFoundException;
import com.warranty.contracts.service.BusinessException;

import com.warranty.support.service.AuditService;

import com.warranty.contracts.domain.Product;
import com.warranty.warranty_service.persistence.ProductEntity;
import com.warranty.warranty_service.persistence.WarrantyRuleEntity;
import com.warranty.warranty_service.repository.ProductRepository;
import com.warranty.warranty_service.repository.WarrantyRuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ProductService {
    private final com.warranty.warranty_service.patterns.behavioral.WarrantyCheckChain warrantyCheckChain =
            new com.warranty.warranty_service.patterns.behavioral.WarrantyCheckChain();
    private final ProductRepository productRepository;
    private final WarrantyRuleRepository ruleRepository;
    private final CustomerClient customerClient;
    private final ClaimsClient claimsClient;
    private final DocumentClient documentClient;
    private final AuditService auditService;

    public ProductService(ProductRepository productRepository, WarrantyRuleRepository ruleRepository,
                          CustomerClient customerClient, ClaimsClient claimsClient,
                          DocumentClient documentClient, AuditService auditService) {
        this.productRepository = productRepository;
        this.ruleRepository = ruleRepository;
        this.customerClient = customerClient;
        this.claimsClient = claimsClient;
        this.documentClient = documentClient;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Product> list(String query) {
        String needle = query == null || query.isBlank() ? null : query.trim().toLowerCase(Locale.ROOT);
        var owners = new java.util.HashMap<UUID, com.warranty.contracts.domain.Customer>();
        return productRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(entity -> {
                    Product dto = WarrantyMapper.toDto(entity);
                    dto.setCustomer(owners.computeIfAbsent(entity.getCustomerId(), customerClient::get));
                    return dto;
                })
                .filter(product -> needle == null || contains(product.getModel(), needle)
                        || contains(product.getSerialNumber(), needle)
                        || contains(product.getRegisteredBy(), needle)
                        || product.getCustomer() != null && contains(product.getCustomer().getFullName(), needle))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Product> listForCustomer(UUID customerId) {
        return productRepository.findByCustomerIdOrderByModelAsc(customerId).stream().map(this::enrich).toList();
    }

    @Transactional(readOnly = true)
    public Product get(UUID id) {
        return enrich(entity(id));
    }

    @Transactional(readOnly = true)
    public Product getBySerial(String serialNumber) {
        return enrich(productRepository.findBySerialNumberIgnoreCase(normalizeSerial(serialNumber))
                .orElseThrow(() -> new NotFoundException("Товар с таким серийным номером не найден")));
    }

    @Transactional
    public Product create(Product data, UUID customerId, UUID ruleId, boolean hasReceipt) {
        customerClient.get(customerId);
        ProductEntity entity = new ProductEntity();
        entity.setCustomerId(customerId);
        entity.setRegisteredBy(data.getRegisteredBy());
        copy(data, entity);
        applyRule(entity, ruleId);
        entity.setVerified(hasReceipt);
        normalizeAndValidate(entity);
        checkUnique(entity, null);
        Product saved = enrich(productRepository.save(entity));
        auditService.info("Warranty", "CREATE", "Product", saved.getId(), "Зарегистрирован товар; чек подтверждён: " + hasReceipt);
        return saved;
    }

    @Transactional
    public Product update(UUID id, Product data, UUID ruleId) {
        ProductEntity product = entity(id);
        String oldValue = product.getSerialNumber() + "; " + product.getWarrantyMonths() + "; " + product.isVerified();
        copy(data, product);
        applyRule(product, ruleId);
        normalizeAndValidate(product);
        checkUnique(product, id);
        Product saved = enrich(productRepository.save(product));
        auditService.info("Warranty", "UPDATE", "Product", id,
                "Было: " + oldValue + "; стало: " + saved.getSerialNumber() + "; " + saved.getWarrantyMonths() + "; " + saved.isVerified());
        return saved;
    }

    @Transactional
    public Product verify(UUID id) {
        ProductEntity product = entity(id);
        product.setVerified(true);
        return enrich(productRepository.save(product));
    }

    @Transactional
    public void delete(UUID id) {
        ProductEntity product = entity(id);
        if (claimsClient.hasClaims(id)) {
            throw new BusinessException("Нельзя удалить товар, по которому есть заявки");
        }
        documentClient.deleteAllForProduct(id);
        productRepository.delete(product);
        auditService.info("Warranty", "DELETE", "Product", id, "Удалён товар");
    }

    @Transactional(readOnly = true)
    public WarrantyAssessment check(String serialNumber, String issueType) {
        Product product = getBySerial(serialNumber);
        WarrantyAssessment assessment = assess(product, LocalDate.now());
        var decision = warrantyCheckChain.evaluate(product, issueType, LocalDate.now());
        return new WarrantyAssessment(product.getId(), product.getModel(), product.getSerialNumber(),
                assessment.active(), product.isVerified(), assessment.endDate(), assessment.message(),
                decision.warranty(), decision.reason());
    }

    public WarrantyAssessment assess(Product product, LocalDate date) {
        LocalDate endDate = product.getWarrantyEndDate();
        boolean active = endDate != null && !date.isAfter(endDate);
        String message = active ? "Гарантия действует до " + endDate : "Гарантия истекла " + endDate;
        return new WarrantyAssessment(product.getId(), product.getModel(), product.getSerialNumber(),
                active, product.isVerified(), endDate, message);
    }

    @Transactional(readOnly = true)
    public boolean existsForCustomer(UUID customerId) {
        return productRepository.existsByCustomerId(customerId);
    }

    private Product enrich(ProductEntity entity) {
        Product dto = WarrantyMapper.toDto(entity);
        dto.setCustomer(customerClient.get(entity.getCustomerId()));
        return dto;
    }

    private ProductEntity entity(UUID id) {
        return productRepository.findById(id).orElseThrow(() -> new NotFoundException("Товар не найден"));
    }

    private void copy(Product data, ProductEntity entity) {
        entity.setModel(data.getModel());
        entity.setSerialNumber(data.getSerialNumber());
        entity.setPurchaseDate(data.getPurchaseDate());
        entity.setPurchasePlace(data.getPurchasePlace());
        entity.setWarrantyMonths(data.getWarrantyMonths());
    }

    private void applyRule(ProductEntity product, UUID ruleId) {
        if (ruleId != null) {
            WarrantyRuleEntity rule = ruleRepository.findById(ruleId)
                    .orElseThrow(() -> new NotFoundException("Правило гарантии не найдено"));
            product.setWarrantyRule(rule);
            product.setWarrantyMonths(rule.getWarrantyMonths());
        } else {
            product.setWarrantyRule(null);
        }
    }

    private void normalizeAndValidate(ProductEntity product) {
        product.setModel(product.getModel() == null ? null : product.getModel().trim());
        product.setSerialNumber(normalizeSerial(product.getSerialNumber()));
        product.setPurchasePlace(product.getPurchasePlace() == null ? null : product.getPurchasePlace().trim());
        if (product.getModel() == null || product.getModel().isBlank()) throw new BusinessException("Укажите модель товара");
        if (product.getSerialNumber() == null || product.getSerialNumber().isBlank()) throw new BusinessException("Укажите серийный номер");
        if (product.getPurchaseDate() == null || product.getPurchaseDate().isAfter(LocalDate.now())) {
            throw new BusinessException("Дата покупки обязательна и не может быть в будущем");
        }
        if (product.getWarrantyMonths() == null || product.getWarrantyMonths() < 1) {
            throw new BusinessException("Выберите правило гарантии или укажите срок не менее 1 месяца");
        }
    }

    private void checkUnique(ProductEntity data, UUID excludedId) {
        productRepository.findBySerialNumberIgnoreCase(data.getSerialNumber()).ifPresent(existing -> {
            if (!existing.getId().equals(excludedId)) {
                auditService.warning("Warranty", "DUPLICATE_SERIAL", "Product", existing.getId(), "Повторная регистрация серийного номера");
                throw new BusinessException("Товар с таким серийным номером уже зарегистрирован");
            }
        });
    }

    private String normalizeSerial(String serialNumber) {
        return serialNumber == null ? null : serialNumber.trim().toUpperCase(Locale.ROOT);
    }

    private boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }
}
