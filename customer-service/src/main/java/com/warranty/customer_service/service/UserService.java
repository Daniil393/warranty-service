package com.warranty.customer_service.service;

import com.warranty.customer_service.persistence.UserAccountEntity;
import com.warranty.customer_service.repository.CustomerRepository;
import com.warranty.customer_service.repository.UserAccountRepository;
import com.warranty.contracts.domain.Customer;
import com.warranty.contracts.domain.Role;
import com.warranty.contracts.domain.UserAccount;
import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.service.NotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {
    private final UserAccountRepository userRepository;
    private final CustomerRepository customerRepository;
    private final CustomerService customerService;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserService(UserAccountRepository userRepository, CustomerRepository customerRepository,
                       CustomerService customerService, PasswordEncoder passwordEncoder, AuditService auditService) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.customerService = customerService;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public UserAccount getByUsername(String username) {
        return toDto(userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new NotFoundException("Учётная запись не найдена")));
    }

    @Transactional(readOnly = true)
    public UserAccount authenticate(String username, String password) {
        UserAccountEntity account = (username.contains("@") ? userRepository.findByCustomer_EmailIgnoreCase(username.trim())
                : userRepository.findByUsernameIgnoreCase(username.trim()))
                .orElseThrow(() -> new BadCredentialsException("Неверный логин или пароль"));
        if (!account.isEnabled() || !passwordEncoder.matches(password, account.getPasswordHash())) {
            throw new BadCredentialsException("Неверный логин или пароль");
        }
        return toDto(account);
    }

    @Transactional
    public UserAccount registerCustomer(String username, String password, String fullName, String phone, String email) {
        if (username == null || !username.matches("[A-Za-z0-9_.-]{4,50}")) {
            throw new BusinessException("Логин: 4–50 латинских букв, цифр, точек, дефисов или подчёркиваний");
        }
        if (password == null || password.length() < 8) {
            throw new BusinessException("Пароль должен содержать не менее 8 символов");
        }
        userRepository.findByUsernameIgnoreCase(username).ifPresent(existing -> {
            throw new BusinessException("Такой логин уже занят");
        });
        Customer customer = customerService.create(new Customer(fullName, phone, email));
        UserAccountEntity account = new UserAccountEntity();
        account.setUsername(username.trim());
        account.setPasswordHash(passwordEncoder.encode(password));
        account.setFullName(fullName.trim());
        account.setRole(Role.CUSTOMER);
        account.setCustomer(customerRepository.getReferenceById(customer.getId()));
        UserAccount saved = toDto(userRepository.save(account));
        auditService.info("Security", "REGISTER", "UserAccount", saved.getId(), "Зарегистрирован клиент");
        return saved;
    }

    @Transactional
    public void linkEngineer(UUID engineerId) {
        UserAccountEntity account = userRepository.findByUsernameIgnoreCase("engineer")
                .orElseThrow(() -> new NotFoundException("Учётная запись инженера не найдена"));
        if (account.getRole() != Role.ENGINEER || !account.isEnabled()) {
            throw new BusinessException("Нет активной учётной записи инженера");
        }
        if (engineerId.equals(account.getEngineerId())) return;
        if (userRepository.existsByEngineerId(engineerId)) {
            throw new BusinessException("Инженер уже связан с другой учётной записью");
        }
        account.setEngineerId(engineerId);
        userRepository.save(account);
    }

    private UserAccountEntity requireAdmin(String actor) {
        return userRepository.findByUsernameIgnoreCase(actor)
                .filter(u -> u.isEnabled() && u.getRole() == Role.ADMIN)
                .orElseThrow(() -> new BusinessException("Требуются права администратора"));
    }

    @Transactional(readOnly = true)
    public java.util.List<UserAccount> accounts(String actor) {
        requireAdmin(actor);
        return userRepository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional
    public void saveAccount(String actor, com.warranty.contracts.domain.AccountChange data) {
        var admin = requireAdmin(actor);
        if (data.confirmation()==null || !passwordEncoder.matches(data.confirmation(),admin.getPasswordHash()))
            throw new BusinessException("Подтвердите действие паролем администратора");
        if (admin.getId().equals(data.id())) throw new BusinessException("Нельзя менять собственную запись в этом разделе");
        if (data.role()==null || data.fullName()==null || data.fullName().isBlank() || data.fullName().length()>255)
            throw new BusinessException("Укажите ФИО и роль");
        var user = data.id()==null ? new UserAccountEntity() : userRepository.findById(data.id())
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        if (data.id()==null) {
            if (data.username()==null || !data.username().matches("[A-Za-z0-9_.-]{4,50}") ||
                    userRepository.findByUsernameIgnoreCase(data.username()).isPresent())
                throw new BusinessException("Логин занят или указан неверно");
            user.setUsername(data.username());
        }
        if (data.id()==null || data.password()!=null && !data.password().isBlank()) {
            if (data.password()==null || data.password().isBlank() || data.password().length()<8 ||
                    data.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
                throw new BusinessException("Введите пароль от 8 символов до 72 байт");
            user.setPasswordHash(passwordEncoder.encode(data.password()));
        }
        if (data.role()==Role.ENGINEER && (data.engineerId()==null ||
                !data.engineerId().equals(user.getEngineerId()) && userRepository.existsByEngineerId(data.engineerId())))
            throw new BusinessException("Выберите свободную карточку инженера");
        user.setEngineerId(data.role()==Role.ENGINEER ? data.engineerId() : null);
        if (data.role()==Role.CUSTOMER) {
            if (data.customerId()==null || (user.getCustomer()==null || !data.customerId().equals(user.getCustomer().getId()))
                    && userRepository.existsByCustomerId(data.customerId()))
                throw new BusinessException("Выберите свободную карточку клиента");
            user.setCustomer(customerRepository.findById(data.customerId()).orElseThrow(() -> new NotFoundException("Клиент не найден")));
        } else user.setCustomer(null);
        user.setFullName(data.fullName().trim());
        user.setRole(data.role());
        user.setEnabled(data.enabled());
        user.setSessionVersion(user.getSessionVersion()==null ? 1L : user.getSessionVersion()+1);
        userRepository.save(user);
        auditService.info("Security", data.id()==null ? "CREATE" : "UPDATE", "UserAccount",user.getId(),
                "Учётная запись " + user.getUsername() + " · " + data.role().getLabel() + (user.isEnabled() ? " · активна" : " · заблокирована"));
    }

    private UserAccount toDto(UserAccountEntity entity) {
        UserAccount dto = new UserAccount(entity.getUsername(), null, entity.getFullName(), entity.getRole());
        dto.setId(entity.getId());
        dto.setSessionVersion(entity.getSessionVersion());
        dto.setCustomer(CustomerMapper.toDto(entity.getCustomer()));
        dto.setEngineerId(entity.getEngineerId());
        dto.setEnabled(entity.isEnabled());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}
