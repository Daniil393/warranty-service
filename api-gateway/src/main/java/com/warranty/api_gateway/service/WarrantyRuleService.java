package com.warranty.api_gateway.service;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.WarrantyRule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

@Service
public class WarrantyRuleService {
    private final RestClient client;

    public WarrantyRuleService(@Value("${services.warranty.url}") String baseUrl) {
        this.client = RestClients.create(baseUrl);
    }

    public List<WarrantyRule> list() {
        return client.get().uri("/rules").retrieve().body(new ParameterizedTypeReference<>() {});
    }
    public WarrantyRule get(UUID id) { return client.get().uri("/rules/{id}", id).retrieve().body(WarrantyRule.class); }
    public WarrantyRule create(WarrantyRule rule) {
        return client.post().uri("/rules").body(rule).retrieve().body(WarrantyRule.class);
    }
    public WarrantyRule update(UUID id, WarrantyRule rule) {
        return client.put().uri("/rules/{id}", id).body(rule).retrieve().body(WarrantyRule.class);
    }
    public void delete(UUID id) { client.delete().uri("/rules/{id}", id).retrieve().toBodilessEntity(); }
}
