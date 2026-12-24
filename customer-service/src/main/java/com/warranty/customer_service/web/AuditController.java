package com.warranty.customer_service.web;

import com.warranty.customer_service.service.AuditService;
import com.warranty.contracts.domain.AuditLog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/audit")
public class AuditController {
    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    public List<AuditLog> list() {
        return auditService.list();
    }

    @PostMapping
    public AuditLog record(@RequestBody AuditLog entry) {
        return auditService.record(entry);
    }
}
