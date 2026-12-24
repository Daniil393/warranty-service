package com.warranty.repair_service.service;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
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

    public Claim get(UUID claimId) {
        return client.get().uri("/claims/{id}/summary", claimId).retrieve().body(Claim.class);
    }

    public Claim changeStatus(UUID claimId, ClaimStatus status, String actor, String comment) {
        return client.post().uri("/claims/{id}/status", claimId)
                .body(new StatusChange(status, actor, comment)).retrieve().body(Claim.class);
    }

    public record StatusChange(ClaimStatus status, String actor, String comment) { }
}
