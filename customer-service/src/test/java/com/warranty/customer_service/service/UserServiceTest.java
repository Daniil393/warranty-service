package com.warranty.customer_service.service;

import com.warranty.customer_service.persistence.CustomerEntity;
import com.warranty.customer_service.persistence.UserAccountEntity;
import com.warranty.customer_service.repository.CustomerRepository;
import com.warranty.customer_service.repository.UserAccountRepository;
import com.warranty.contracts.domain.Customer;
import com.warranty.contracts.domain.Role;
import com.warranty.contracts.domain.UserAccount;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserServiceTest {
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void registrationCreatesLinkedCustomerAndSecurePassword() {
        UserAccountRepository users = mock(UserAccountRepository.class);
        CustomerRepository customers = mock(CustomerRepository.class);
        CustomerService customerService = mock(CustomerService.class);
        Customer customer = new Customer("Новый Клиент", "+79111111111", "new@example.com");
        customer.setId(UUID.randomUUID());
        CustomerEntity customerEntity = new CustomerEntity();
        customerEntity.setId(customer.getId());
        customerEntity.setFullName(customer.getFullName());
        customerEntity.setPhone(customer.getPhone());
        customerEntity.setEmail(customer.getEmail());
        when(customerService.create(any())).thenReturn(customer);
        when(customers.getReferenceById(customer.getId())).thenReturn(customerEntity);
        when(users.save(any())).thenAnswer(invocation -> {
            UserAccountEntity entity = invocation.getArgument(0);
            entity.setId(UUID.randomUUID());
            return entity;
        });
        UserService service = new UserService(users, customers, customerService, passwordEncoder, mock(AuditService.class));

        UserAccount account = service.registerCustomer("newclient", "strongPassword25",
                customer.getFullName(), customer.getPhone(), customer.getEmail());

        assertThat(account.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(account.getCustomerId()).isEqualTo(customer.getId());
        assertThat(account.getPasswordHash()).isNull();
    }

    @Test
    void authenticationChecksPassword() {
        UserAccountRepository users = mock(UserAccountRepository.class);
        UserAccountEntity account = new UserAccountEntity();
        account.setUsername("client");
        account.setPasswordHash(passwordEncoder.encode("strongPassword25"));
        account.setFullName("Иван Петров");
        account.setRole(Role.CUSTOMER);
        when(users.findByUsernameIgnoreCase("client")).thenReturn(Optional.of(account));
        UserService service = new UserService(users, mock(CustomerRepository.class), mock(CustomerService.class),
                passwordEncoder, mock(AuditService.class));

        assertThat(service.authenticate("client", "strongPassword25").getUsername()).isEqualTo("client");
        assertThatThrownBy(() -> service.authenticate("client", "wrong")).isInstanceOf(BadCredentialsException.class);
    }
}
