package com.warranty.warranty_service.service;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.Customer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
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

    public Customer findByPhone(String phone) {
        List<Customer> result = client.get().uri("/customers?phone={phone}", phone).retrieve()
                .body(new ParameterizedTypeReference<>() {});
        return result == null || result.isEmpty() ? null : result.get(0);
    }
}
