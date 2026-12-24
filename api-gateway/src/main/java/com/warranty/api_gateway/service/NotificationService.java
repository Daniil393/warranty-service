package com.warranty.api_gateway.service;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.NotificationLog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {
    private final RestClient client;
    private final ClaimService claimService;

    public NotificationService(@Value("${services.notifications.url}") String baseUrl, ClaimService claimService) {
        this.client = RestClients.create(baseUrl);
        this.claimService = claimService;
    }

    public List<NotificationLog> forClaim(UUID claimId) {
        List<NotificationLog> entries = client.get().uri("/notifications?claimId={claimId}", claimId).retrieve()
                .body(new ParameterizedTypeReference<>() {});
        return entries == null ? List.of() : entries.stream().map(this::enrich).toList();
    }

    public List<NotificationLog> recent() {
        List<NotificationLog> entries = client.get().uri("/notifications").retrieve()
                .body(new ParameterizedTypeReference<>() {});
        return entries == null ? List.of() : entries.stream().map(this::enrich).toList();
    }

    private NotificationLog enrich(NotificationLog entry) {
        if (entry != null && entry.getClaimId() != null) entry.setClaim(claimService.get(entry.getClaimId()));
        return entry;
    }
}
