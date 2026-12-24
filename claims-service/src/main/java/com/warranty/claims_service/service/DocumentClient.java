package com.warranty.claims_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class DocumentClient {
    private final RestClient client;

    public DocumentClient(@Value("${services.documents.url}") String baseUrl) {
        this.client = com.warranty.support.service.RestClients.create(baseUrl);
    }

    public boolean hasAct(UUID id) {
        var documents = client.get().uri("/documents?claimId={id}", id).retrieve()
                .body(com.warranty.contracts.domain.Document[].class);
        return documents != null && java.util.Arrays.stream(documents)
                .anyMatch(d -> d.getType() == com.warranty.contracts.domain.DocumentType.ACT);
    }

    public void deleteAllForClaim(UUID claimId) {
        client.delete().uri("/internal/documents/claim/{claimId}", claimId).retrieve().toBodilessEntity();
    }
}
