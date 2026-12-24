package com.warranty.api_gateway.service;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.UserAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class UserService {
    private final RestClient client;

    public UserService(@Value("${services.customer.url}") String baseUrl) {
        this.client = RestClients.create(baseUrl);
    }

    public java.util.List<UserAccount> accounts() {
        return client.get().uri("/internal/accounts").retrieve().body(new org.springframework.core.ParameterizedTypeReference<>() {});
    }

    public void saveAccount(com.warranty.contracts.domain.AccountChange change) {
        client.post().uri("/internal/accounts").body(change).retrieve().toBodilessEntity();
    }

    public UserAccount getByUsername(String username) {
        return client.get().uri("/users/by-username/{username}", username).retrieve().body(UserAccount.class);
    }

    public UserAccount authenticate(String username, String password) {
        return client.post().uri("/auth/login").body(new LoginRequest(username, password))
                .retrieve().body(UserAccount.class);
    }

    public UserAccount registerCustomer(String username, String password, String fullName, String phone, String email) {
        return client.post().uri("/auth/register")
                .body(new RegistrationRequest(username, password, fullName, phone, email))
                .retrieve().body(UserAccount.class);
    }

    private record LoginRequest(String username, String password) { }
    private record RegistrationRequest(String username, String password, String fullName, String phone, String email) { }
}
