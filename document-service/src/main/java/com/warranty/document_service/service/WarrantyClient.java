package com.warranty.document_service.service;

import com.warranty.contracts.domain.Product;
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

    public Product getProduct(UUID id) {
        return client.get().uri("/products/{id}", id).retrieve().body(Product.class);
    }

    public void verify(UUID id) {
        client.post().uri("/products/{id}/verify", id).retrieve().toBodilessEntity();
    }
}
