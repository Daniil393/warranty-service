package com.warranty.document_service.service;

import com.warranty.contracts.domain.Claim;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class ClaimsClient {
    private final RestClient client;

    public ClaimsClient(@Value("${services.claims.url}") String baseUrl) {
        this.client = com.warranty.support.service.RestClients.create(baseUrl);
    }

    public Claim getClaim(UUID id) {
        return client.get().uri("/claims/{id}/summary", id).retrieve().body(Claim.class);
    }
}
