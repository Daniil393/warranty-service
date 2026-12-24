package com.warranty.customer_service.service;

import com.warranty.customer_service.persistence.CustomerEntity;
import com.warranty.customer_service.repository.CustomerRepository;
import com.warranty.customer_service.repository.UserAccountRepository;
import com.warranty.contracts.domain.Customer;
import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.service.NotFoundException;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class CustomerService {
    private final CustomerRepository customerRepository;
    private final UserAccountRepository userAccountRepository;
    private final WarrantyClient warrantyClient;
    private final AuditService auditService;
    private final Validator validator;

    public CustomerService(CustomerRepository customerRepository, UserAccountRepository userAccountRepository,
                           WarrantyClient warrantyClient, AuditService auditService, Validator validator) {
        this.customerRepository = customerRepository;
        this.userAccountRepository = userAccountRepository;
        this.warrantyClient = warrantyClient;
        this.auditService = auditService;
        this.validator = validator;
    }

    @Transactional(readOnly = true)
    public List<Customer> list(String query) {
        String needle = query == null || query.isBlank() ? null : query.trim().toLowerCase(Locale.ROOT);
        String phone = needle == null ? "" : compactPhone(needle);
        return customerRepository.findAllByOrderByFullNameAsc().stream()
                .filter(customer -> needle == null || contains(customer.getFullName(), needle)
                        || !phone.isEmpty() && compactPhone(customer.getPhone()).contains(phone)
                        || contains(customer.getEmail(), needle))
                .map(CustomerMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public Customer get(UUID id) {
        return CustomerMapper.toDto(entity(id));
    }

    @Transactional(readOnly = true)
    public Customer findByPhone(String phone) {
        if (phone == null || phone.isBlank()) return null;
        return customerRepository.findByNormalizedPhone(compactPhone(phone)).stream()
                .findFirst().map(CustomerMapper::toDto).orElse(null);
    }

    @Transactional
    public Customer create(Customer data) {
        CustomerEntity entity = validatedCustomer(data);
        checkUnique(entity, null);
        Customer saved = CustomerMapper.toDto(customerRepository.save(entity));
        auditService.info("Customer", "CREATE", "Customer", saved.getId(), "Создана карточка клиента");
        return saved;
    }

    @Transactional
    public Customer update(UUID id, Customer data) {
        CustomerEntity customer = entity(id);
        CustomerEntity changes = validatedCustomer(data);
        checkUnique(changes, id);
        customer.setFullName(changes.getFullName());
        customer.setPhone(changes.getPhone());
        customer.setEmail(changes.getEmail());
        Customer saved = CustomerMapper.toDto(customerRepository.save(customer));
        auditService.info("Customer", "UPDATE", "Customer", id, "Обновлена карточка клиента");
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        CustomerEntity customer = entity(id);
        if (warrantyClient.hasProducts(id) || userAccountRepository.existsByCustomerId(id)) {
            throw new BusinessException("Нельзя удалить клиента, к которому привязаны товары или учётная запись");
        }
        customerRepository.delete(customer);
        auditService.info("Customer", "DELETE", "Customer", id, "Удалена карточка клиента");
    }

    private CustomerEntity entity(UUID id) {
        return customerRepository.findById(id).orElseThrow(() -> new NotFoundException("Клиент не найден"));
    }

    private CustomerEntity validatedCustomer(Customer data) {
        var violations = validator.validate(data);
        if (!violations.isEmpty()) throw new BusinessException(violations.iterator().next().getMessage());
        CustomerEntity customer = CustomerMapper.toEntity(data);
        customer.setFullName(customer.getFullName().trim());
        customer.setPhone(compactPhone(customer.getPhone()));
        customer.setEmail(customer.getEmail() == null || customer.getEmail().isBlank() ? null
                : customer.getEmail().trim().toLowerCase(Locale.ROOT));
        return customer;
    }

    private String compactPhone(String value) {
        return value.replace(" ", "").replace("-", "").replace("(", "").replace(")", "");
    }

    private void checkUnique(CustomerEntity data, UUID excludedId) {
        if (customerRepository.findByNormalizedPhone(data.getPhone()).stream()
                .anyMatch(existing -> !existing.getId().equals(excludedId))) {
            throw new BusinessException("Клиент с таким телефоном уже существует");
        }
        if (data.getEmail() != null) {
            customerRepository.findByEmailIgnoreCase(data.getEmail()).ifPresent(existing -> {
                if (!existing.getId().equals(excludedId)) {
                    throw new BusinessException("Клиент с таким email уже существует");
                }
            });
        }
    }

    private boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }
}
