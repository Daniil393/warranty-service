package com.warranty.warranty_service.service;

import com.warranty.support.service.RestClients;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class ClaimsClient {
    private final RestClient client;

    public ClaimsClient(@Value("${services.claims.url}") String baseUrl) {
        this.client = RestClients.create(baseUrl);
    }

    public boolean hasClaims(UUID productId) {
        Boolean result = client.get().uri("/claims/internal/exists?productId={productId}", productId)
                .retrieve().body(Boolean.class);
        return Boolean.TRUE.equals(result);
    }
}
