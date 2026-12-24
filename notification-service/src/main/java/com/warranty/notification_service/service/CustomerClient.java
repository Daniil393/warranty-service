package com.warranty.notification_service.service;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.Customer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class CustomerClient {
    private final RestClient client;

    public CustomerClient(@Value("${services.customer.url}") String baseUrl) {
        this.client = RestClients.create(baseUrl);
    }

    public Customer get(UUID id) {
        return client.get().uri("/customers/{id}", id).retrieve().body(Customer.class);
    }
}
