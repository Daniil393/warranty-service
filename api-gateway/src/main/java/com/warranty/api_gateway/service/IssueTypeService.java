package com.warranty.api_gateway.service;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.IssueType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

@Service
public class IssueTypeService {
    private final RestClient client;

    public IssueTypeService(@Value("${services.claims.url}") String baseUrl) {
        this.client = RestClients.create(baseUrl);
    }

    public List<IssueType> list() {
        return client.get().uri("/issue-types").retrieve().body(new ParameterizedTypeReference<>() {});
    }
    public List<IssueType> active() {
        return client.get().uri("/issue-types?activeOnly=true").retrieve().body(new ParameterizedTypeReference<>() {});
    }
    public IssueType get(UUID id) { return client.get().uri("/issue-types/{id}", id).retrieve().body(IssueType.class); }
    public IssueType create(IssueType issueType) {
        return client.post().uri("/issue-types").body(issueType).retrieve().body(IssueType.class);
    }
    public IssueType update(UUID id, IssueType issueType) {
        return client.put().uri("/issue-types/{id}", id).body(issueType).retrieve().body(IssueType.class);
    }
    public void delete(UUID id) { client.delete().uri("/issue-types/{id}", id).retrieve().toBodilessEntity(); }
}
