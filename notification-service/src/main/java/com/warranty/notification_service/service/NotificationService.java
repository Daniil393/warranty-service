package com.warranty.notification_service.service;

import com.warranty.support.service.AuditService;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.Customer;
import com.warranty.contracts.domain.NotificationLog;
import com.warranty.contracts.domain.NotificationStatus;
import com.warranty.contracts.domain.NotificationTemplate;
import com.warranty.contracts.domain.Product;
import com.warranty.contracts.event.ClaimStatusChangedEvent;
import com.warranty.notification_service.patterns.behavioral.NotificationContentRenderer;
import com.warranty.notification_service.patterns.creational.NotificationSenderFactory;
import com.warranty.notification_service.patterns.structural.NotificationSender;
import com.warranty.notification_service.persistence.NotificationLogEntity;
import com.warranty.notification_service.persistence.NotificationTemplateEntity;
import com.warranty.notification_service.repository.NotificationLogRepository;
import com.warranty.notification_service.repository.NotificationTemplateRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {
    private final NotificationTemplateRepository templateRepository;
    private final NotificationLogRepository logRepository;
    private final NotificationSenderFactory senderFactory;
    private final NotificationContentRenderer contentRenderer;
    private final CustomerClient customerClient;
    private final ClaimsClient claimsClient;
    private final AuditService auditService;

    public NotificationService(NotificationTemplateRepository templateRepository, NotificationLogRepository logRepository,
                               NotificationSenderFactory senderFactory, NotificationContentRenderer contentRenderer,
                               CustomerClient customerClient, ClaimsClient claimsClient, AuditService auditService) {
        this.templateRepository = templateRepository;
        this.logRepository = logRepository;
        this.senderFactory = senderFactory;
        this.contentRenderer = contentRenderer;
        this.customerClient = customerClient;
        this.claimsClient = claimsClient;
        this.auditService = auditService;
    }

    @Transactional
    public void notifyStatusChanged(ClaimStatusChangedEvent event) {
        Claim claim = claim(event);
        List<NotificationTemplateEntity> templates = templateRepository.findByEventTypeAndActiveTrue(event.newStatus().name());
        for (NotificationTemplateEntity template : templates) {
            String message = contentRenderer.render(template.getBodyTemplate(), template.getChannel(), claim);
            NotificationSender.DeliveryResult delivery = senderFactory.create(template.getChannel()).send(claim, message);
            NotificationLogEntity entry = new NotificationLogEntity();
            entry.setClaimId(claim.getId());
            entry.setChannel(template.getChannel());
            entry.setRecipient(delivery.recipient());
            entry.setStatus(delivery.status());
            entry.setMessage(message);
            entry.setAttempts(delivery.attempts());
            if (delivery.status() == NotificationStatus.SENT) entry.setSentAt(LocalDateTime.now());
            logRepository.save(entry);
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationLog> forClaim(UUID claimId) {
        return logRepository.findByClaimIdOrderBySentAtDesc(claimId).stream().map(NotificationMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationLog> recent() {
        return logRepository.findTop100ByOrderBySentAtDesc().stream().map(NotificationMapper::toDto).toList();
    }

    @Transactional
    public void deleteAllForClaim(UUID claimId) {
        logRepository.deleteByClaimId(claimId);
    }

    @Scheduled(fixedDelayString = "${app.retry-delay-ms:300000}", initialDelayString = "${app.retry-delay-ms:300000}")
    @Transactional
    public void retryFailed() {
        List<NotificationLogEntity> retries = logRepository
                .findByStatusAndAttemptsLessThanAndNextRetryAtBefore(NotificationStatus.FAILED, 3, LocalDateTime.now());
        for (NotificationLogEntity entry : retries) {
            try {
                Claim claim = claimsClient.get(entry.getClaimId());
                NotificationSender.DeliveryResult result = senderFactory.create(entry.getChannel()).send(claim, entry.getMessage());
                entry.setAttempts(entry.getAttempts() + Math.max(1, result.attempts()));
                entry.setStatus(result.status());
                entry.setRecipient(result.recipient());
                if (result.status() == NotificationStatus.SENT) {
                    entry.setSentAt(LocalDateTime.now());
                    entry.setNextRetryAt(null);
                } else {
                    entry.setNextRetryAt(LocalDateTime.now().plusMinutes(5));
                }
                auditService.warning("Notification", "RETRY", "Claim", entry.getClaimId(), "Повторная отправка уведомления");
            } catch (RuntimeException exception) {
                entry.setAttempts(entry.getAttempts() + 1);
                entry.setNextRetryAt(LocalDateTime.now().plusMinutes(5));
                auditService.error("Notification", "RETRY_ERROR", "Claim", entry.getClaimId(), "Повторная отправка не удалась");
            }
        }
    }

    private Claim claim(ClaimStatusChangedEvent event) {
        Customer customer = customerClient.get(event.customerId());
        Product product = new Product();
        product.setModel(event.productModel());
        Claim claim = new Claim();
        claim.setId(event.claimId());
        claim.setStatus(event.newStatus());
        claim.setCustomer(customer);
        claim.setProduct(product);
        return claim;
    }
}
