package com.warranty.notification_service.patterns.structural;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.NotificationChannel;
import com.warranty.contracts.domain.NotificationStatus;
import com.warranty.support.service.AuditService;

public abstract class NotificationSender {
    public abstract NotificationChannel channel();

    public abstract DeliveryResult send(Claim claim, String message);

    public static final class AuditedNotificationSender extends NotificationSender {
        private final NotificationSender delegate;
        private final AuditService auditService;

        public AuditedNotificationSender(NotificationSender delegate, AuditService auditService) {
            this.delegate = delegate;
            this.auditService = auditService;
        }

        @Override
        public NotificationChannel channel() {
            return delegate.channel();
        }

        @Override
        public DeliveryResult send(Claim claim, String message) {
            DeliveryResult result = delegate.send(claim, message);
            auditService.info("Notification", result.status() == NotificationStatus.SENT ? "LOCAL_SENT" : "SKIPPED",
                    "Claim", claim.getId(), "Канал " + channel() + "; статус " + result.status());
            return result;
        }
    }

    public record DeliveryResult(String recipient, NotificationStatus status, int attempts) {
    }
}
