package com.warranty.support.config;

import com.warranty.support.service.AuditService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
public class AuditAutoConfiguration {
    @Bean
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "services.customer.url")
    AuditService auditService(@Value("${services.customer.url}") String customerServiceUrl) {
        return new AuditService(customerServiceUrl);
    }
}
