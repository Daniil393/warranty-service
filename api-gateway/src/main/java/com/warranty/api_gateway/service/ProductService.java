package com.warranty.api_gateway.service;
import com.warranty.contracts.service.WarrantyAssessment;
import com.warranty.contracts.service.NotFoundException;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.Product;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class ProductService {
    private final RestClient client;

    public ProductService(@Value("${services.warranty.url}") String baseUrl) {
        this.client = RestClients.create(baseUrl);
    }

    public List<Product> list(String query) {
        String uri = query == null || query.isBlank() ? "/products" : "/products?query={query}";
        return client.get().uri(uri, query).retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Product> listForCustomer(UUID customerId) {
        return client.get().uri("/products?customerId={customerId}", customerId).retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }

    public Product get(UUID id) {
        return client.get().uri("/products/{id}", id).retrieve().body(Product.class);
    }

    public Product getBySerial(String serialNumber) {
        return client.get().uri("/products?query={serial}", serialNumber).retrieve()
                .body(new ParameterizedTypeReference<List<Product>>() {}).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Товар с таким серийным номером не найден"));
    }

    public Product create(Product product, UUID customerId, UUID ruleId, boolean hasReceipt) {
        String uri = "/products?customerId=" + customerId + (ruleId == null ? "" : "&ruleId=" + ruleId) + "&hasReceipt=" + hasReceipt;
        return client.post().uri(uri).body(product).retrieve().body(Product.class);
    }

    public Product update(UUID id, Product product, UUID ruleId) {
        String uri = "/products/{id}" + (ruleId == null ? "" : "?ruleId=" + ruleId);
        return client.put().uri(uri, id).body(product).retrieve().body(Product.class);
    }

    public void delete(UUID id) {
        client.delete().uri("/products/{id}", id).retrieve().toBodilessEntity();
    }

    public WarrantyAssessment check(String serialNumber) {
        return client.get().uri("/warranty/check?serial={serial}", serialNumber).retrieve().body(WarrantyAssessment.class);
    }

    public WarrantyAssessment assess(Product product, LocalDate date) {
        LocalDate endDate = product.getWarrantyEndDate();
        boolean active = endDate != null && !date.isAfter(endDate);
        String message = active ? "Гарантия действует до " + endDate : "Гарантия истекла " + endDate;
        return new WarrantyAssessment(product.getId(), product.getModel(), product.getSerialNumber(),
                active, product.isVerified(), endDate, message);
    }
}
