package com.warranty.repair_service.config;

import com.warranty.repair_service.persistence.EngineerEntity;
import com.warranty.repair_service.repository.EngineerRepository;
import com.warranty.repair_service.service.CustomerClient;
import com.warranty.contracts.domain.Role;
import com.warranty.contracts.domain.UserAccount;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;

@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String DEMO_NAME = "Алексей Смирнов";
    private static final String DEMO_CENTER = "СЦ «Пермь-Центр»";
    private final EngineerRepository engineerRepository;
    private final CustomerClient customerClient;

    public DataInitializer(EngineerRepository engineerRepository, CustomerClient customerClient) {
        this.engineerRepository = engineerRepository;
        this.customerClient = customerClient;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (engineerRepository.count() == 0) {
            save(DEMO_NAME, DEMO_CENTER, "Электроника и бытовая техника");
            save("Мария Кузнецова", "СЦ «Мотивилиха»", "Климатическая техника");
        }

        UserAccount account;
        try {
            account = customerClient.demoEngineer();
        } catch (HttpClientErrorException.NotFound missing) {
            log.warn("Демонстрационная учётная запись engineer отсутствует");
            return;
        }
        if (account == null || account.getId() == null || account.getRole() != Role.ENGINEER || !account.isEnabled()) return;

        // Сохраняем назначение, даже если администратор переименовал карточку.
        if (account.getEngineerId() != null && engineerRepository.existsById(account.getEngineerId())) return;
        var candidates = engineerRepository.findByUserId(account.getId());
        if (candidates.isEmpty() && DEMO_NAME.equals(account.getFullName())) {
            candidates = engineerRepository.findByFullNameAndServiceCenter(DEMO_NAME, DEMO_CENTER);
            if (candidates.isEmpty()) {
                candidates = java.util.List.of(save(DEMO_NAME, DEMO_CENTER, "Электроника и бытовая техника"));
            }
        }
        if (candidates.size() != 1) {
            log.warn("Невозможно однозначно определить карточку для engineer");
            return;
        }
        EngineerEntity engineer = candidates.getFirst();
        if ((engineer.getUserId() != null && !account.getId().equals(engineer.getUserId()))
                || customerClient.hasUserForEngineer(engineer.getId())) {
            log.warn("Карточка инженера уже связана с другим пользователем");
            return;
        }
        customerClient.linkDemoEngineer(engineer.getId());
    }

    private EngineerEntity save(String fullName, String center, String specialization) {
        EngineerEntity engineer = new EngineerEntity();
        engineer.setFullName(fullName);
        engineer.setServiceCenter(center);
        engineer.setSpecialization(specialization);
        return engineerRepository.save(engineer);
    }
}
