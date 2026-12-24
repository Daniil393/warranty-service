package com.warranty.warranty_service.config;

import com.warranty.contracts.domain.Customer;
import com.warranty.warranty_service.persistence.ProductEntity;
import com.warranty.warranty_service.persistence.WarrantyRuleEntity;
import com.warranty.warranty_service.repository.ProductRepository;
import com.warranty.warranty_service.repository.WarrantyRuleRepository;
import com.warranty.warranty_service.service.CustomerClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
public class DataInitializer implements CommandLineRunner {
    private final WarrantyRuleRepository ruleRepository;
    private final ProductRepository productRepository;
    private final CustomerClient customerClient;
    private final String demoCustomerPhone;

    public DataInitializer(WarrantyRuleRepository ruleRepository, ProductRepository productRepository,
                           CustomerClient customerClient, @Value("${app.demo-customer-phone}") String demoCustomerPhone) {
        this.ruleRepository = ruleRepository;
        this.productRepository = productRepository;
        this.customerClient = customerClient;
        this.demoCustomerPhone = demoCustomerPhone;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedRules();
        seedProduct();
    }

    private void seedRules() {
        if (ruleRepository.count() > 0) return;
        saveRule("Электроника", 12, "Механические повреждения; Залитие");
        saveRule("Бытовая техника", 24, "Механические повреждения; Залитие; Несоблюдение правил эксплуатации");
        saveRule("Климатическая техника", 24, "Засорение фильтров; Механические повреждения");
        saveRule("Электроинструмент", 24, "Износ расходных материалов; Механические повреждения");
    }

    private void saveRule(String category, int months, String exclusions) {
        WarrantyRuleEntity rule = new WarrantyRuleEntity();
        rule.setModelCategory(category);
        rule.setWarrantyMonths(months);
        rule.setExcludedIssues(exclusions);
        ruleRepository.save(rule);
    }

    private void seedProduct() {
        if (productRepository.count() > 0) return;
        Customer customer = null;
        for (int attempt = 0; attempt < 10 && customer == null; attempt++) {
            try {
                customer = customerClient.findByPhone(demoCustomerPhone);
            } catch (org.springframework.web.client.RestClientException exception) {
                if (attempt == 9) throw exception;
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Запуск прерван", interrupted);
                }
            }
        }
        if (customer == null) return;
        ProductEntity product = new ProductEntity();
        product.setCustomerId(customer.getId());
        product.setWarrantyRule(ruleRepository.findByModelCategoryIgnoreCase("Электроника").orElseThrow());
        product.setModel("Vivobook X15");
        product.setSerialNumber("DE-X15-001");
        product.setPurchaseDate(LocalDate.now().minusMonths(2));
        product.setPurchasePlace("магазин");
        product.setWarrantyMonths(12);
        product.setVerified(false);
        productRepository.save(product);
    }
}
