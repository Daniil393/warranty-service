package com.warranty.repair_service.service;

import com.warranty.contracts.domain.UserAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.UUID;

@Component
public class CustomerClient {
    private final RestClient client;

    public CustomerClient(@Value("${services.customer.url}") String baseUrl) {
        this.client = com.warranty.support.service.RestClients.create(baseUrl);
    }

    public boolean hasUserForEngineer(UUID engineerId) {
        Boolean result = client.get().uri("/internal/users/exists?engineerId={engineerId}", engineerId)
                .retrieve().body(Boolean.class);
        return Boolean.TRUE.equals(result);
    }

    public UserAccount demoEngineer() {
        // HTTP может стать доступен до фиксации начальных данных Customer Service.
        var retry = new RetryTemplate(RetryPolicy.builder().maxRetries(10).delay(Duration.ofSeconds(1))
                .includes(ResourceAccessException.class, HttpClientErrorException.NotFound.class).build());
        return retry.invoke(() -> client.get().uri("/users/by-username/engineer").retrieve().body(UserAccount.class));
    }

    public void linkDemoEngineer(UUID engineerId) {
        client.post().uri("/users/engineer/link?engineerId={engineerId}", engineerId).retrieve().toBodilessEntity();
    }
}
