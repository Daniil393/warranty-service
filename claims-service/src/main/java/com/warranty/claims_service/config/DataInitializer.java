package com.warranty.claims_service.config;

import com.warranty.claims_service.persistence.IssueTypeEntity;
import com.warranty.claims_service.repository.IssueTypeRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements CommandLineRunner {
    private final IssueTypeRepository issueTypeRepository;

    public DataInitializer(IssueTypeRepository issueTypeRepository) {
        this.issueTypeRepository = issueTypeRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (issueTypeRepository.count() > 0) return;
        save("Не включается", "Устройство не подаёт признаков работы");
        save("Не заряжается", "Аккумулятор не заряжается или быстро разряжается");
        save("Посторонний шум", "Посторонний шум, треск или вибрация");
        save("Перегрев", "Температура устройства выше нормы");
        save("Механические повреждения", "Повреждения корпуса или разъёмов");
        save("Залитие", "Попадание жидкости внутрь устройства");
    }

    private void save(String name, String description) {
        IssueTypeEntity issueType = new IssueTypeEntity();
        issueType.setName(name);
        issueType.setDescription(description);
        issueTypeRepository.save(issueType);
    }
}
