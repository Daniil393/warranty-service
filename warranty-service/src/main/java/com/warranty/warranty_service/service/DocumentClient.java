package com.warranty.warranty_service.service;

import com.warranty.support.service.RestClients;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class DocumentClient {
    private final RestClient client;

    public DocumentClient(@Value("${services.documents.url}") String baseUrl) {
        this.client = RestClients.create(baseUrl);
    }

    public void deleteAllForProduct(UUID productId) {
        client.delete().uri("/internal/documents/product/{productId}", productId).retrieve().toBodilessEntity();
    }
}
