package com.warranty.api_gateway.service;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.Engineer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

@Service
public class EngineerService {
    private final RestClient client;

    public EngineerService(@Value("${services.repair.url}") String baseUrl) {
        this.client = RestClients.create(baseUrl);
    }

    public List<Engineer> list() {
        return client.get().uri("/engineers").retrieve().body(new ParameterizedTypeReference<>() {});
    }
    public Engineer get(UUID id) { return client.get().uri("/engineers/{id}", id).retrieve().body(Engineer.class); }
    public Engineer create(Engineer engineer) {
        return client.post().uri("/engineers").body(engineer).retrieve().body(Engineer.class);
    }
    public Engineer update(UUID id, Engineer engineer) {
        return client.put().uri("/engineers/{id}", id).body(engineer).retrieve().body(Engineer.class);
    }
    public void delete(UUID id) { client.delete().uri("/engineers/{id}", id).retrieve().toBodilessEntity(); }
}
