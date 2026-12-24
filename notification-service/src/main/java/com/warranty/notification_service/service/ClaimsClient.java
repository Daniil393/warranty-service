package com.warranty.notification_service.service;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.Claim;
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

    public Claim get(UUID id) {
        return client.get().uri("/claims/{id}", id).retrieve().body(Claim.class);
    }
}
