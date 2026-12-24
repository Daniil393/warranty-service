package com.warranty.api_gateway.service;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.RepairCase;
import com.warranty.contracts.domain.RepairResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class RepairService {
    private final RestClient client;
    private final ClaimService claimService;

    public RepairService(@Value("${services.repair.url}") String baseUrl, ClaimService claimService) {
        this.client = RestClients.create(baseUrl);
        this.claimService = claimService;
    }

    public List<RepairCase> list(UUID engineerId) {
        return summary(engineerId).stream().map(this::enrich).toList();
    }

    public List<RepairCase> summary(UUID engineerId) {
        String uri = engineerId == null ? "/repair-cases" : "/repair-cases?engineerId=" + engineerId;
        List<RepairCase> repairs = client.get().uri(uri).retrieve().body(new ParameterizedTypeReference<>() {});
        return repairs == null ? List.of() : repairs;
    }

    public RepairCase get(UUID id) {
        return enrich(client.get().uri("/repair-cases/{id}", id).retrieve().body(RepairCase.class));
    }

    public RepairCase getByClaim(UUID claimId) {
        try {
            return enrich(client.get().uri("/repair-cases/claim/{claimId}", claimId).retrieve().body(RepairCase.class));
        } catch (HttpClientErrorException.NotFound exception) {
            return null;
        }
    }

    public void dispatch(UUID claimId, UUID engineerId) {
        claimService.dispatch(claimId, engineerId);
    }

    public RepairCase create(UUID claimId, UUID engineerId) {
        if (!engineerId.equals(claimService.get(claimId).getAssignedEngineerId()))
            throw new org.springframework.security.access.AccessDeniedException("Заявка не назначена вам");
        return enrich(client.post().uri("/repair-cases").body(new CreateRepairRequest(claimId, engineerId))
                .retrieve().body(RepairCase.class));
    }

    public RepairCase assign(UUID id, UUID engineerId) {
        return enrich(client.post().uri("/repair-cases/{id}/assign", id).body(new AssignRequest(engineerId))
                .retrieve().body(RepairCase.class));
    }

    public RepairCase saveDiagnosis(UUID id, String diagnosis) {
        return enrich(client.post().uri("/repair-cases/{id}/diagnosis", id).body(new DiagnosisRequest(diagnosis))
                .retrieve().body(RepairCase.class));
    }

    public RepairCase complete(UUID id, String workPerformed, RepairResult result, BigDecimal cost) {
        return enrich(client.post().uri("/repair-cases/{id}/complete", id)
                .body(new CompleteRepairRequest(workPerformed, result, cost)).retrieve().body(RepairCase.class));
    }

    public void delete(UUID id) {
        client.delete().uri("/repair-cases/{id}", id).retrieve().toBodilessEntity();
    }

    private RepairCase enrich(RepairCase repair) {
        if (repair != null) repair.setClaim(claimService.get(repair.getClaimId()));
        return repair;
    }

    private record CreateRepairRequest(UUID claimId, UUID engineerId) { }
    private record AssignRequest(UUID engineerId) { }
    private record DiagnosisRequest(String diagnosis) { }
    private record CompleteRepairRequest(String workPerformed, RepairResult result, BigDecimal cost) { }
}
