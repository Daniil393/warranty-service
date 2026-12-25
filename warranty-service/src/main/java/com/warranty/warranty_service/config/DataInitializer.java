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
    @Value("${app.demo-products:true}")
    private boolean demoProducts;
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager db;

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
        if (demoProducts && db.find(CatalogSeed.class, "dealer-v1") == null) seedProduct();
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
        LocalDate today = LocalDate.now();
        for (Item item : CATALOG) {
            if (productRepository.findBySerialNumberIgnoreCase(item.serial()).isPresent()) continue;
            var rule = ruleRepository.findByModelCategoryIgnoreCase(item.category()).orElse(null);
            if (rule == null) continue;
            ProductEntity product = new ProductEntity();
            product.setCustomerId(customer.getId());
            product.setRegisteredBy("dealer");
            product.setWarrantyRule(rule);
            product.setModel(item.model());
            product.setSerialNumber(item.serial());
            product.setPurchaseDate(today.minusMonths(item.monthsAgo()));
            product.setPurchasePlace("Пермь · Электротовары");
            product.setWarrantyMonths(rule.getWarrantyMonths());
            product.setVerified(false);
            productRepository.save(product);
        }
        db.persist(new CatalogSeed("dealer-v1"));
    }

    private record Item(String serial, String model, String category, int monthsAgo) {}

    private static final java.util.List<Item> CATALOG = java.util.List.of(
            new Item("DE-X15-001", "Vivobook X15", "Электроника", 2),
            new Item("DE-EL-002", "Смартфон Samsung Galaxy A55", "Электроника", 5),
            new Item("DE-EL-003", "Монитор LG 24MP400", "Электроника", 16),
            new Item("DE-BT-001", "Чайник Bosch TWK3A011", "Бытовая техника", 3),
            new Item("DE-BT-002", "Пылесос Philips FC9352", "Бытовая техника", 11),
            new Item("DE-BT-003", "Микроволновая печь Samsung MS23K3513", "Бытовая техника", 28),
            new Item("DE-KL-001", "Кондиционер Ballu BSLI-09HN1", "Климатическая техника", 7),
            new Item("DE-KL-002", "Увлажнитель воздуха Xiaomi Smart Humidifier 2", "Климатическая техника", 1),
            new Item("DE-KL-003", "Конвектор Electrolux ECH/AG-1500", "Климатическая техника", 19),
            new Item("DE-IN-001", "Шуруповёрт Makita DF333D", "Электроинструмент", 4),
            new Item("DE-IN-002", "Перфоратор Bosch GBH 2-26", "Электроинструмент", 27),
            new Item("DE-IN-003", "Электролобзик Makita 4329", "Электроинструмент", 8));
}
