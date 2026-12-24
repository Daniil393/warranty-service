package com.warranty.notification_service.web;

import com.warranty.contracts.domain.NotificationLog;
import com.warranty.contracts.domain.NotificationTemplate;
import com.warranty.notification_service.service.NotificationService;
import com.warranty.notification_service.service.NotificationTemplateService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class NotificationController {
    private final NotificationService notificationService;
    private final NotificationTemplateService templateService;

    public NotificationController(NotificationService notificationService, NotificationTemplateService templateService) {
        this.notificationService = notificationService;
        this.templateService = templateService;
    }

    @GetMapping("/notifications")
    public List<NotificationLog> list(@RequestParam(required = false) UUID claimId) {
        return claimId == null ? notificationService.recent() : notificationService.forClaim(claimId);
    }

    @DeleteMapping("/internal/notifications/claim/{claimId}")
    public void deleteForClaim(@PathVariable UUID claimId) { notificationService.deleteAllForClaim(claimId); }

    @GetMapping("/notification-templates")
    public List<NotificationTemplate> templates() { return templateService.list(); }
    @GetMapping("/notification-templates/{id}")
    public NotificationTemplate template(@PathVariable UUID id) { return templateService.get(id); }
    @PostMapping("/notification-templates")
    public NotificationTemplate create(@Valid @RequestBody NotificationTemplate template) { return templateService.create(template); }
    @PutMapping("/notification-templates/{id}")
    public NotificationTemplate update(@PathVariable UUID id, @Valid @RequestBody NotificationTemplate template) {
        return templateService.update(id, template);
    }
    @DeleteMapping("/notification-templates/{id}")
    public void delete(@PathVariable UUID id) { templateService.delete(id); }
}
