package com.warranty.warranty_service.patterns.behavioral;

import com.warranty.contracts.domain.Product;
import com.warranty.contracts.domain.WarrantyRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Цепочка проверки гарантии")
class WarrantyCheckChainTest {
    private static final LocalDate PURCHASE_DATE = LocalDate.of(2026, 1, 1);
    private static final LocalDate END_DATE = LocalDate.of(2027, 1, 1);

    private WarrantyCheckChain chain;
    private Product product;

    @BeforeEach
    void setUp() {
        chain = new WarrantyCheckChain();
        product = new Product();
        product.setPurchaseDate(PURCHASE_DATE);
        product.setWarrantyMonths(12);
        WarrantyRule rule = new WarrantyRule("Электроника", 12, "Механические повреждения; Залитие");
        product.setWarrantyRule(rule);
    }

    @Test
    void evaluate_WhenPeriodAndIssueAreValid_ReturnsWarranty() {
        WarrantyCheckChain.Decision result = chain.evaluate(product, "Не включается", PURCHASE_DATE.plusMonths(3));

        assertThat(result.warranty()).isTrue();
        assertThat(result.reason()).contains("Гарантия активна");
    }

    @Test
    void evaluate_WhenDateEqualsLastWarrantyDay_ReturnsWarranty() {
        WarrantyCheckChain.Decision result = chain.evaluate(product, "Не включается", END_DATE);

        assertThat(result.warranty()).isTrue();
    }

    @Test
    void evaluate_WhenDateIsAfterLastWarrantyDay_ReturnsNotWarranty() {
        WarrantyCheckChain.Decision result = chain.evaluate(product, "Не включается", END_DATE.plusDays(1));

        assertThat(result.warranty()).isFalse();
        assertThat(result.reason()).contains("истёк");
    }

    @Test
    void evaluate_WhenExclusionHasDifferentCase_ReturnsNotWarranty() {
        WarrantyCheckChain.Decision result = chain.evaluate(product, "механические повреждения", PURCHASE_DATE);

        assertThat(result.warranty()).isFalse();
        assertThat(result.reason()).contains("исключения");
    }

    @Test
    void evaluate_WhenPurchaseDateIsMissing_ReturnsNotWarranty() {
        product.setPurchaseDate(null);

        WarrantyCheckChain.Decision result = chain.evaluate(product, "Не включается", END_DATE);

        assertThat(result.warranty()).isFalse();
    }

    @Test
    void evaluate_WhenWarrantyMonthsAreMissing_ReturnsNotWarranty() {
        product.setWarrantyMonths(null);

        WarrantyCheckChain.Decision result = chain.evaluate(product, "Не включается", END_DATE);

        assertThat(result.warranty()).isFalse();
    }

    @Test
    void evaluate_WhenRuleAndIssueAreMissing_DoesNotThrowAndApprovesActivePeriod() {
        product.setWarrantyRule(null);

        WarrantyCheckChain.Decision result = chain.evaluate(product, null, PURCHASE_DATE);

        assertThat(result.warranty()).isTrue();
    }
}
