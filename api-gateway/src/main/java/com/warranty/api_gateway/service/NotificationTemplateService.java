package com.warranty.api_gateway.service;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.NotificationTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationTemplateService {
    private final RestClient client;

    public NotificationTemplateService(@Value("${services.notifications.url}") String baseUrl) {
        this.client = RestClients.create(baseUrl);
    }

    public List<NotificationTemplate> list() {
        return client.get().uri("/notification-templates").retrieve().body(new ParameterizedTypeReference<>() {});
    }
    public NotificationTemplate get(UUID id) {
        return client.get().uri("/notification-templates/{id}", id).retrieve().body(NotificationTemplate.class);
    }
    public NotificationTemplate create(NotificationTemplate template) {
        return client.post().uri("/notification-templates").body(template).retrieve().body(NotificationTemplate.class);
    }
    public NotificationTemplate update(UUID id, NotificationTemplate template) {
        return client.put().uri("/notification-templates/{id}", id).body(template).retrieve().body(NotificationTemplate.class);
    }
    public void delete(UUID id) {
        client.delete().uri("/notification-templates/{id}", id).retrieve().toBodilessEntity();
    }
}
