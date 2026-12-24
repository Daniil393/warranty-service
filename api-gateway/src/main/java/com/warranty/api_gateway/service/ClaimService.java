package com.warranty.api_gateway.service;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.ClaimStatusLog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.UUID;

@Service
public class ClaimService {
    private final RestClient client;

    public ClaimService(@Value("${services.claims.url}") String baseUrl) {
        this.client = RestClients.create(baseUrl);
    }

    public List<Claim> list(ClaimStatus status, String query, UUID customerId, UUID engineerId) {
        UriComponentsBuilder uri = UriComponentsBuilder.fromUriString("/claims");
        if (status != null) uri.queryParam("status", status);
        if (query != null && !query.isBlank()) uri.queryParam("query", query);
        if (customerId != null) uri.queryParam("customerId", customerId);
        if (engineerId != null) uri.queryParam("engineerId", engineerId);
        return client.get().uri(uri.build().toUriString()).retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public boolean existsForProduct(UUID productId) {
        return Boolean.TRUE.equals(client.get().uri("/claims/internal/exists?productId={id}", productId)
                .retrieve().body(Boolean.class));
    }

    public Claim get(UUID id) {
        return client.get().uri("/claims/{id}", id).retrieve().body(Claim.class);
    }

    public Claim create(UUID productId, String issueType, String description, String actor) {
        return client.post().uri("/claims").body(new CreateClaimRequest(productId, issueType, description, actor))
                .retrieve().body(Claim.class);
    }

    public Claim update(UUID id, String issueType, String description) {
        return client.put().uri("/claims/{id}", id).body(new UpdateClaimRequest(issueType, description))
                .retrieve().body(Claim.class);
    }

    public void dispatch(UUID id, UUID engineerId) {
        client.post().uri("/claims/{id}/dispatch?engineerId={engineer}", id, engineerId)
                .retrieve().toBodilessEntity();
    }

    public Claim changeStatus(UUID id, ClaimStatus status, String actor, String comment) {
        return client.post().uri("/claims/{id}/status", id).body(new ChangeStatusRequest(status, actor, comment))
                .retrieve().body(Claim.class);
    }

    public void delete(UUID id) {
        client.delete().uri("/claims/{id}", id).retrieve().toBodilessEntity();
    }

    public List<ClaimStatusLog> history(UUID claimId) {
        return client.get().uri("/claims/{id}/history", claimId).retrieve().body(new ParameterizedTypeReference<>() {});
    }

    private record CreateClaimRequest(UUID productId, String issueType, String description, String actor) { }
    private record UpdateClaimRequest(String issueType, String description) { }
    private record ChangeStatusRequest(ClaimStatus status, String actor, String comment) { }
}
