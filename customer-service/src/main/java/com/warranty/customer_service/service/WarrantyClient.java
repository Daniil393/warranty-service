package com.warranty.customer_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class WarrantyClient {
    private final RestClient client;

    public WarrantyClient(@Value("${services.warranty.url}") String baseUrl) {
        this.client = com.warranty.support.service.RestClients.create(baseUrl);
    }

    public boolean hasProducts(UUID customerId) {
        Boolean result = client.get().uri("/internal/products/exists?customerId={customerId}", customerId)
                .retrieve().body(Boolean.class);
        return Boolean.TRUE.equals(result);
    }
}
