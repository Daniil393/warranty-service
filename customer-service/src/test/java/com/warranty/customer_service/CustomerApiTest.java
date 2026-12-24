package com.warranty.customer_service;

import com.warranty.customer_service.persistence.CustomerEntity;
import com.warranty.customer_service.repository.CustomerRepository;
import com.warranty.customer_service.repository.UserAccountRepository;
import com.warranty.contracts.domain.Customer;
import com.warranty.contracts.domain.UserAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:customers;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class CustomerApiTest {
    @Autowired CustomerRepository customers;
    @Autowired UserAccountRepository users;
    @LocalServerPort int port;
    private RestClient api;

    @BeforeEach
    void connect() {
        api = RestClient.create("http://127.0.0.1:" + port);
    }

    @Test
    void demoEngineerCanSignInAndReloadAssignedProfile(@Value("${app.demo-password}") String password) {
        assertThat(users.findByUsernameIgnoreCase("engineer").orElseThrow().getEngineerId()).isNull();
        UUID id = UUID.randomUUID();
        api.post().uri("/users/engineer/link?engineerId={id}", id).retrieve().toBodilessEntity();
        api.post().uri("/users/engineer/link?engineerId={id}", id).retrieve().toBodilessEntity();
        UserAccount login = api.post().uri("/auth/login")
                .body(Map.of("username", "engineer", "password", password)).retrieve().body(UserAccount.class);
        assertThat(login.getEngineerId()).isEqualTo(id);
        assertThat(api.get().uri("/users/by-username/engineer").retrieve()
                .body(UserAccount.class).getEngineerId()).isEqualTo(id);
    }

    @ParameterizedTest
    @ValueSource(strings = {"+12025550123", "+7900123456", "+790012345678", "+7900123456789012345",
            "+790012345678901234567890123456789", "+7 (900 123-45-67", "+7900abc4567", " "})
    void rejectsInvalidPhonesOnRegistrationAndCreation(String phone) {
        long count = customers.count();
        assertThatThrownBy(() -> register("invalid", phone, ""))
                .isInstanceOf(HttpClientErrorException.BadRequest.class);
        assertThatThrownBy(() -> create(phone)).isInstanceOf(HttpClientErrorException.BadRequest.class);
        assertThat(customers.count()).isEqualTo(count);
        assertThat(users.findByUsernameIgnoreCase("invalid")).isEmpty();
    }

    @Test
    void registrationAppliesCustomerEmailValidation() {
        assertThatThrownBy(() -> register("bademail", "+79001234566", "not-an-email"))
                .isInstanceOf(HttpClientErrorException.BadRequest.class);
        assertThat(users.findByUsernameIgnoreCase("bademail")).isEmpty();
    }

    @Test
    void normalizesBeforeSearchAndUniquenessChecksAndProtectsUpdates() {
        Customer customer = register("newclient", "+7 (900) 123-45-67", "").getCustomer();
        assertThat(customer.getPhone()).isEqualTo("+79001234567");
        for (String key : new String[]{"query", "phone"}) {
            Customer[] found = api.get().uri("/customers?" + key + "={number}", "+7 900 123-45-67")
                    .retrieve().body(Customer[].class);
            assertThat(found).extracting(Customer::getId).containsExactly(customer.getId());
        }
        assertThatThrownBy(() -> create("+79001234567")).isInstanceOf(HttpClientErrorException.BadRequest.class);
        Customer other = create("+79001234568");
        for (String invalid : new String[]{"+7 900 123 45 67", "+49001234567"}) {
            assertThatThrownBy(() -> update(other, invalid)).isInstanceOf(HttpClientErrorException.BadRequest.class);
        }
        assertThat(customers.findById(other.getId()).orElseThrow().getPhone()).isEqualTo("+79001234568");
        assertThat(update(other, "+7 900 123-45-68").getPhone()).isEqualTo("+79001234568");
    }

    @Test
    void recognizesPreviouslyStoredFormattedNumber() {
        CustomerEntity old = new CustomerEntity();
        old.setFullName("Клиент");
        old.setPhone("+7 901 234-56-78");
        customers.save(old);
        assertThatThrownBy(() -> create("+79012345678")).isInstanceOf(HttpClientErrorException.BadRequest.class);
    }

    @Test
    void canSignInWithCustomerEmailIgnoringCase() {
        var account = register("emailclient", "+79001234561", "test@example.ru");
        var signedIn = api.post().uri("/auth/login")
                .body(Map.of("username", "Test@example.ru", "password", "testPass25"))
                .retrieve().body(UserAccount.class);
        assertThat(signedIn.getUsername()).isEqualTo(account.getUsername());
    }

    private UserAccount register(String login, String phone, String email) {
        return api.post().uri("/auth/register").body(Map.of("username", login, "password", "testPass25",
                "fullName", "Клиент", "phone", phone, "email", email)).retrieve().body(UserAccount.class);
    }

    private Customer create(String phone) {
        return api.post().uri("/customers").body(new Customer("Клиент", phone, null)).retrieve().body(Customer.class);
    }

    private Customer update(Customer customer, String phone) {
        return api.put().uri("/customers/{id}", customer.getId()).body(new Customer("Клиент", phone, null))
                .retrieve().body(Customer.class);
    }
}
