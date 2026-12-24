package com.warranty.notification_service.config;

import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.NotificationChannel;
import com.warranty.notification_service.persistence.NotificationTemplateEntity;
import com.warranty.notification_service.repository.NotificationTemplateRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements CommandLineRunner {
    private final NotificationTemplateRepository templateRepository;

    public DataInitializer(NotificationTemplateRepository templateRepository) {
        this.templateRepository = templateRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (templateRepository.count() > 0) return;
        for (ClaimStatus status : ClaimStatus.values()) {
            save(status.name(), NotificationChannel.EMAIL, "Статус заявки изменён: {status}",
                    "Статус заявки {claimId}: {status}. Товар: {model}.");
        }
        save(ClaimStatus.READY.name(), NotificationChannel.SMS, "Товар готов",
                "Заявка {claimId}: товар {model} готов к выдаче.");
    }

    private void save(String event, NotificationChannel channel, String subject, String body) {
        NotificationTemplateEntity template = new NotificationTemplateEntity();
        template.setEventType(event);
        template.setChannel(channel);
        template.setSubject(subject);
        template.setBodyTemplate(body);
        templateRepository.save(template);
    }
}
