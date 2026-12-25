package com.warranty.warranty_service.service;
import com.warranty.contracts.service.WarrantyAssessment;
import com.warranty.contracts.service.NotFoundException;
import com.warranty.contracts.service.BusinessException;

import com.warranty.support.service.AuditService;

import com.warranty.contracts.domain.Customer;
import com.warranty.contracts.domain.Product;
import com.warranty.warranty_service.persistence.ProductEntity;
import com.warranty.warranty_service.persistence.WarrantyRuleEntity;
import com.warranty.warranty_service.repository.ProductRepository;
import com.warranty.warranty_service.repository.WarrantyRuleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Unit-тесты Warranty Service")
class ProductServiceTest {
    private ProductRepository productRepository;
    private ProductService productService;
    private ProductEntity product;

    @Test
    void searchesByDealerAndReturnsRegistrationAuthor() {
        product.setRegisteredBy("dealer-a");
        when(productRepository.findAllByOrderByCreatedAtDesc()).thenReturn(java.util.List.of(product));

        assertThat(productService.list("DEALER-A")).extracting(Product::getRegisteredBy)
                .containsExactly("dealer-a");
        assertThat(productService.list("dealer-b")).isEmpty();
    }

    @BeforeEach
    void setUp() {
        productRepository = mock(ProductRepository.class);
        WarrantyRuleRepository ruleRepository = mock(WarrantyRuleRepository.class);
        CustomerClient customerClient = mock(CustomerClient.class);
        ClaimsClient claimsClient = mock(ClaimsClient.class);
        DocumentClient documentClient = mock(DocumentClient.class);
        AuditService auditService = mock(AuditService.class);
        productService = new ProductService(productRepository, ruleRepository, customerClient,
                claimsClient, documentClient, auditService);

        WarrantyRuleEntity rule = new WarrantyRuleEntity();
        rule.setId(UUID.randomUUID());
        rule.setModelCategory("Электроника");
        rule.setWarrantyMonths(12);
        rule.setExcludedIssues("Механические повреждения; Залитие");
        product = new ProductEntity();
        product.setId(UUID.randomUUID());
        product.setCustomerId(UUID.randomUUID());
        product.setWarrantyRule(rule);
        product.setModel("DemoBook X15");
        product.setSerialNumber("DEMO-X15-001");
        product.setPurchaseDate(LocalDate.now().minusMonths(2));
        product.setWarrantyMonths(12);
        when(productRepository.findBySerialNumberIgnoreCase("DEMO-X15-001")).thenReturn(Optional.of(product));
        when(customerClient.get(product.getCustomerId())).thenReturn(new Customer("Иван Петров", "+79000000001", null));
    }

    @Test
    void check_WhenIssueIsCovered_ReturnsActiveWarranty() {
        WarrantyAssessment result = productService.check("DEMO-X15-001", "Не включается");

        assertThat(result.active()).isTrue();
        assertThat(result.warranty()).isTrue();
    }

    @Test
    void check_WhenIssueIsExcluded_ReturnsNotWarranty() {
        WarrantyAssessment result = productService.check("DEMO-X15-001", "Механические повреждения");

        assertThat(result.warranty()).isFalse();
        assertThat(result.reason()).contains("исключения");
    }

    @Test
    void assess_WhenDateEqualsWarrantyEnd_ReturnsActive() {
        Product dto = WarrantyMapper.toDto(product);
        LocalDate endDate = product.getPurchaseDate().plusMonths(12);

        WarrantyAssessment result = productService.assess(dto, endDate);

        assertThat(result.active()).isTrue();
    }

    @Test
    void assess_WhenDateIsOneDayAfterWarrantyEnd_ReturnsInactive() {
        Product dto = WarrantyMapper.toDto(product);
        LocalDate endDate = product.getPurchaseDate().plusMonths(12);

        WarrantyAssessment result = productService.assess(dto, endDate.plusDays(1));

        assertThat(result.active()).isFalse();
    }

    @Test
    void create_WhenSerialDuplicatedIgnoringCase_ThrowsException() {
        Product duplicate = validProduct();
        duplicate.setSerialNumber("demo-x15-001");

        assertThatThrownBy(() -> productService.create(duplicate, UUID.randomUUID(), null, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("уже зарегистрирован");
        verify(productRepository, never()).save(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void create_WhenModelIsBlank_ThrowsException(String model) {
        Product data = validProduct();
        data.setModel(model);

        assertThatThrownBy(() -> productService.create(data, UUID.randomUUID(), null, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("модель");
        verify(productRepository, never()).save(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void create_WhenSerialIsBlank_ThrowsException(String serial) {
        Product data = validProduct();
        data.setSerialNumber(serial);

        assertThatThrownBy(() -> productService.create(data, UUID.randomUUID(), null, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("серийный номер");
        verify(productRepository, never()).save(any());
    }

    @Test
    void create_WhenPurchaseDateIsNull_ThrowsException() {
        Product data = validProduct();
        data.setPurchaseDate(null);

        assertThatThrownBy(() -> productService.create(data, UUID.randomUUID(), null, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Дата покупки");
    }

    @Test
    void create_WhenPurchaseDateIsInFuture_ThrowsException() {
        Product data = validProduct();
        data.setPurchaseDate(LocalDate.now().plusDays(1));

        assertThatThrownBy(() -> productService.create(data, UUID.randomUUID(), null, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("будущем");
    }

    @Test
    void create_WhenWarrantyMonthsAreNull_ThrowsException() {
        Product data = validProduct();
        data.setWarrantyMonths(null);

        assertThatThrownBy(() -> productService.create(data, UUID.randomUUID(), null, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("1 месяца");
    }

    @Test
    void create_WhenWarrantyMonthsAreZero_ThrowsException() {
        Product data = validProduct();
        data.setWarrantyMonths(0);

        assertThatThrownBy(() -> productService.create(data, UUID.randomUUID(), null, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("1 месяца");
    }

    @Test
    void create_WhenDataIsValid_NormalizesSerialAndSavesProduct() {
        Product data = validProduct();
        data.setSerialNumber("new-001");
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Product result = productService.create(data, UUID.randomUUID(), null, true);

        assertThat(result.getSerialNumber()).isEqualTo("NEW-001");
        assertThat(result.isVerified()).isTrue();
        verify(productRepository).save(any(ProductEntity.class));
    }

    @Test
    void getBySerial_WhenProductDoesNotExist_ThrowsNotFoundException() {
        when(productRepository.findBySerialNumberIgnoreCase("UNKNOWN")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getBySerial("UNKNOWN"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("не найден");
    }

    private Product validProduct() {
        Product data = new Product();
        data.setModel("Test Printer");
        data.setSerialNumber("TEST-001");
        data.setPurchaseDate(LocalDate.now().minusDays(1));
        data.setWarrantyMonths(12);
        return data;
    }
}
