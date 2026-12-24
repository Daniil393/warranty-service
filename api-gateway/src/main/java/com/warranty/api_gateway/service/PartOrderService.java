package com.warranty.api_gateway.service;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.PartOrder;
import com.warranty.contracts.domain.PartStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class PartOrderService {
    private final RestClient client;
    private final RepairService repairService;

    public PartOrderService(@Value("${services.repair.url}") String baseUrl, RepairService repairService) {
        this.client = RestClients.create(baseUrl);
        this.repairService = repairService;
    }

    public PartOrder get(UUID id) {
        return enrich(client.get().uri("/part-orders/{id}", id).retrieve().body(PartOrder.class));
    }

    public List<PartOrder> forRepair(UUID repairId) {
        List<PartOrder> orders = client.get().uri("/part-orders/repair/{repairId}", repairId).retrieve()
                .body(new ParameterizedTypeReference<>() {});
        return orders == null ? List.of() : orders.stream().map(this::enrich).toList();
    }

    public PartOrder create(UUID repairId, String partName, String supplier, LocalDate expectedDate, BigDecimal cost) {
        return enrich(client.post().uri("/part-orders")
                .body(new PartRequest(repairId, partName, supplier, expectedDate, cost)).retrieve().body(PartOrder.class));
    }

    public PartOrder update(UUID id, String partName, String supplier, LocalDate expectedDate, BigDecimal cost) {
        return enrich(client.put().uri("/part-orders/{id}", id)
                .body(new PartRequest(null, partName, supplier, expectedDate, cost)).retrieve().body(PartOrder.class));
    }

    public PartOrder changeStatus(UUID id, PartStatus status) {
        return enrich(client.post().uri("/part-orders/{id}/status", id).body(new StatusRequest(status))
                .retrieve().body(PartOrder.class));
    }

    public void delete(UUID id) {
        client.delete().uri("/part-orders/{id}", id).retrieve().toBodilessEntity();
    }

    private PartOrder enrich(PartOrder order) {
        if (order != null) order.setRepairCase(repairService.get(order.getRepairCaseId()));
        return order;
    }

    private record PartRequest(UUID repairId, String partName, String supplier, LocalDate expectedDate, BigDecimal cost) { }
    private record StatusRequest(PartStatus status) { }
}
