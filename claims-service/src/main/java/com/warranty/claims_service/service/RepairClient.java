package com.warranty.claims_service.service;

import com.warranty.contracts.domain.PartOrder;
import com.warranty.contracts.domain.RepairCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

@Component
public class RepairClient {
    private final RestClient client;

    public RepairClient(@Value("${services.repair.url}") String baseUrl) {
        this.client = com.warranty.support.service.RestClients.create(baseUrl);
    }

    public RepairCase getByClaim(UUID claimId) {
        try {
            return client.get().uri("/repair-cases/claim/{claimId}", claimId).retrieve().body(RepairCase.class);
        } catch (HttpClientErrorException.NotFound exception) {
            return null;
        }
    }

    public List<RepairCase> list(UUID engineerId) {
        String uri = engineerId == null ? "/repair-cases" : "/repair-cases?engineerId=" + engineerId;
        return client.get().uri(uri).retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<PartOrder> parts(UUID repairId) {
        return client.get().uri("/part-orders/repair/{repairId}", repairId).retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }
}
