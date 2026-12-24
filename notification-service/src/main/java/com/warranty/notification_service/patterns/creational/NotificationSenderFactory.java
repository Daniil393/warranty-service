package com.warranty.notification_service.patterns.creational;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.NotificationChannel;
import com.warranty.contracts.domain.NotificationStatus;
import com.warranty.notification_service.patterns.structural.NotificationSender;
import com.warranty.notification_service.patterns.structural.NotificationSender.AuditedNotificationSender;
import com.warranty.notification_service.patterns.structural.NotificationSender.DeliveryResult;
import com.warranty.support.service.AuditService;
import org.springframework.stereotype.Component;

@Component
public class NotificationSenderFactory {
    private final AuditService auditService;

    public NotificationSenderFactory(AuditService auditService) {
        this.auditService = auditService;
    }

    public NotificationSender create(NotificationChannel channel) {
        NotificationSender sender = switch (channel) {
            case EMAIL -> new EmailSender();
            case SMS -> new SmsSender();
            case PUSH -> new PushSender();
        };
        return new AuditedNotificationSender(sender, auditService);
    }

    private abstract static class LocalSender extends NotificationSender {
        @Override
        public DeliveryResult send(Claim claim, String message) {
            String recipient = recipient(claim);
            NotificationStatus status = recipient == null ? NotificationStatus.SKIPPED : NotificationStatus.SENT;
            return new DeliveryResult(recipient == null ? "Не указан" : recipient, status,
                    status == NotificationStatus.SENT ? 1 : 0);
        }

        protected abstract String recipient(Claim claim);
    }

    private static final class EmailSender extends LocalSender {
        @Override
        public NotificationChannel channel() {
            return NotificationChannel.EMAIL;
        }

        @Override
        protected String recipient(Claim claim) {
            return claim.getCustomer().getEmail();
        }
    }

    private static final class SmsSender extends LocalSender {
        @Override
        public NotificationChannel channel() {
            return NotificationChannel.SMS;
        }

        @Override
        protected String recipient(Claim claim) {
            return claim.getCustomer().getPhone();
        }
    }

    private static final class PushSender extends LocalSender {
        @Override
        public NotificationChannel channel() {
            return NotificationChannel.PUSH;
        }

        @Override
        protected String recipient(Claim claim) {
            return claim.getCustomer().getId().toString();
        }
    }
}
