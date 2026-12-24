package com.warranty.customer_service.config;

import com.warranty.customer_service.persistence.CustomerEntity;
import com.warranty.customer_service.persistence.UserAccountEntity;
import com.warranty.customer_service.repository.CustomerRepository;
import com.warranty.customer_service.repository.UserAccountRepository;
import com.warranty.contracts.domain.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements CommandLineRunner {
    private final CustomerRepository customerRepository;
    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DataInitializer(CustomerRepository customerRepository, UserAccountRepository userRepository,
                           PasswordEncoder passwordEncoder, @Value("${app.demo-password}") String demoPassword) {
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) return;
        CustomerEntity customer = new CustomerEntity();
        customer.setFullName("Иван Петров");
        customer.setPhone("+79000000001");
        customer.setEmail("client@example.com");
        customer = customerRepository.save(customer);
        saveUser("admin", "Администратор системы", Role.ADMIN, null);
        saveUser("manager", "Руководитель сервиса", Role.MANAGER, null);
        saveUser("operator", "Оператор поддержки", Role.OPERATOR, null);
        saveUser("dealer", "Сотрудник дилера", Role.DEALER, null);
        saveUser("client", customer.getFullName(), Role.CUSTOMER, customer);
        saveUser("engineer", "Алексей Смирнов", Role.ENGINEER, null);
    }

    private void saveUser(String username, String fullName, Role role, CustomerEntity customer) {
        UserAccountEntity account = new UserAccountEntity();
        account.setUsername(username);
        account.setPasswordHash(passwordEncoder.encode(demoPassword));
        account.setFullName(fullName);
        account.setRole(role);
        account.setCustomer(customer);
        userRepository.save(account);
    }
}
