package com.warranty.notification_service.patterns.behavioral;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.NotificationChannel;
import com.warranty.contracts.service.BusinessException;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class NotificationContentRenderer {
    private final List<NotificationContentStrategy> strategies = List.of(
            new EmailContentStrategy(), new SmsContentStrategy(), new PushContentStrategy());

    public String render(String template, NotificationChannel channel, Claim claim) {
        return strategies.stream()
                .filter(strategy -> strategy.supports(channel))
                .findFirst()
                .orElseThrow(() -> new BusinessException("Канал уведомления не поддерживается"))
                .render(template, claim);
    }

    private interface NotificationContentStrategy {
        boolean supports(NotificationChannel channel);

        String render(String template, Claim claim);

        default String interpolate(String template, Claim claim) {
            return template
                    .replace("{claimId}", claim.getId().toString())
                    .replace("{status}", claim.getStatus().getLabel())
                    .replace("{model}", claim.getProduct().getModel());
        }
    }

    private static final class EmailContentStrategy implements NotificationContentStrategy {
        @Override
        public boolean supports(NotificationChannel channel) {
            return channel == NotificationChannel.EMAIL;
        }

        @Override
        public String render(String template, Claim claim) {
            return interpolate(template, claim);
        }
    }

    private static final class SmsContentStrategy implements NotificationContentStrategy {
        @Override
        public boolean supports(NotificationChannel channel) {
            return channel == NotificationChannel.SMS;
        }

        @Override
        public String render(String template, Claim claim) {
            String message = interpolate(template, claim);
            return message.length() <= 160 ? message : message.substring(0, 157) + "...";
        }
    }

    private static final class PushContentStrategy implements NotificationContentStrategy {
        @Override
        public boolean supports(NotificationChannel channel) {
            return channel == NotificationChannel.PUSH;
        }

        @Override
        public String render(String template, Claim claim) {
            return interpolate(template, claim);
        }
    }
}
