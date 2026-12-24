package com.warranty.api_gateway.service;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.Customer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

@Service
public class CustomerService {
    private final RestClient client;

    public CustomerService(@Value("${services.customer.url}") String baseUrl) {
        this.client = RestClients.create(baseUrl);
    }

    public List<Customer> list(String query) {
        String uri = query == null || query.isBlank() ? "/customers" : "/customers?query={query}";
        return client.get().uri(uri, query).retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Customer get(UUID id) {
        return client.get().uri("/customers/{id}", id).retrieve().body(Customer.class);
    }

    public Customer create(Customer customer) {
        return client.post().uri("/customers").body(customer).retrieve().body(Customer.class);
    }

    public Customer update(UUID id, Customer customer) {
        return client.put().uri("/customers/{id}", id).body(customer).retrieve().body(Customer.class);
    }

    public void delete(UUID id) {
        client.delete().uri("/customers/{id}", id).retrieve().toBodilessEntity();
    }
}
