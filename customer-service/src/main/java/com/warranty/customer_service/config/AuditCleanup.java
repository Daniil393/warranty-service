package com.warranty.customer_service.config;

import com.warranty.customer_service.service.AuditService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AuditCleanup {
    private final AuditService auditService;

    public AuditCleanup(AuditService auditService) {
        this.auditService = auditService;
    }

    @Scheduled(cron = "0 30 2 * * *")
    public void cleanup() {
        auditService.cleanup();
    }
}
