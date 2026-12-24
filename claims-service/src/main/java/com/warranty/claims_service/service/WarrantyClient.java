package com.warranty.claims_service.service;

import com.warranty.contracts.domain.Product;
import com.warranty.contracts.service.WarrantyAssessment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class WarrantyClient {
    private final RestClient client;

    public WarrantyClient(@Value("${services.warranty.url}") String baseUrl) {
        this.client = com.warranty.support.service.RestClients.create(baseUrl);
    }

    public Product getProduct(UUID id) {
        return client.get().uri("/products/{id}", id).retrieve().body(Product.class);
    }

    public WarrantyAssessment check(String serial, String issueType) {
        return client.get().uri("/warranty/check?serial={serial}&issueType={issueType}", serial, issueType)
                .retrieve().body(WarrantyAssessment.class);
    }
}
