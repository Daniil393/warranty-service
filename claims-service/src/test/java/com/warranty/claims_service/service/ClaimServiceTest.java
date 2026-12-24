package com.warranty.claims_service.service;

import com.warranty.claims_service.persistence.ClaimEntity;
import com.warranty.claims_service.persistence.IssueTypeEntity;
import com.warranty.claims_service.repository.ClaimRepository;
import com.warranty.claims_service.repository.ClaimStatusLogRepository;
import com.warranty.claims_service.repository.IssueTypeRepository;
import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.Customer;
import com.warranty.contracts.domain.Product;
import com.warranty.contracts.domain.RepairCase;
import com.warranty.contracts.domain.RepairResult;
import com.warranty.support.service.AuditService;
import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.service.NotFoundException;
import com.warranty.contracts.service.WarrantyAssessment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Unit-тесты Claims Service")
class ClaimServiceTest {
    private ClaimRepository claimRepository;
    private ClaimStatusLogRepository statusLogRepository;
    private IssueTypeRepository issueTypeRepository;
    private RepairClient repairClient;
    private ClaimEventPublisher eventPublisher;
    private ClaimService claimService;
    private ClaimEntity claim;
    private Product product;

    @BeforeEach
    void setUp() {
        claimRepository = mock(ClaimRepository.class);
        statusLogRepository = mock(ClaimStatusLogRepository.class);
        issueTypeRepository = mock(IssueTypeRepository.class);
        WarrantyClient warrantyClient = mock(WarrantyClient.class);
        repairClient = mock(RepairClient.class);
        DocumentClient documentClient = mock(DocumentClient.class);
        eventPublisher = mock(ClaimEventPublisher.class);
        AuditService auditService = mock(AuditService.class);
        claimService = new ClaimService(claimRepository, statusLogRepository, issueTypeRepository,
                warrantyClient, repairClient, documentClient, eventPublisher, auditService);

        Customer customer = new Customer("Иван Петров", "+79000000001", "client@example.com");
        customer.setId(UUID.randomUUID());
        product = new Product();
        product.setId(UUID.randomUUID());
        product.setCustomer(customer);
        product.setModel("DemoBook X15");
        product.setSerialNumber("DEMO-X15-001");
        claim = new ClaimEntity();
        claim.setId(UUID.randomUUID());
        claim.setProductId(product.getId());
        claim.setCustomerId(customer.getId());
        claim.setStatus(ClaimStatus.CHECKING);
        claim.setIssueType("Не включается");
        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));
        when(warrantyClient.getProduct(product.getId())).thenReturn(product);
        when(warrantyClient.check(product.getSerialNumber(), "Не включается")).thenReturn(new WarrantyAssessment(
                product.getId(), product.getModel(), product.getSerialNumber(), true, true,
                LocalDate.now().plusMonths(10), "Гарантия активна", true, "Гарантия активна"));
        IssueTypeEntity issueType = new IssueTypeEntity();
        issueType.setName("Не включается");
        when(issueTypeRepository.findByNameIgnoreCase("Не включается")).thenReturn(Optional.of(issueType));
        when(claimRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void create_WhenDataIsValid_ChecksWarrantyAndMovesToChecking() {
        ClaimEntity created = prepareCreate();

        Claim result = claimService.create(product.getId(), "Не включается", "Не реагирует", "client");

        assertThat(result.getStatus()).isEqualTo(ClaimStatus.CHECKING);
        assertThat(result.isWarranty()).isTrue();
        assertThat(created.getStatus()).isEqualTo(ClaimStatus.CHECKING);
    }

    @Test
    void create_WhenOutboxWriteFails_PropagatesFailureForRollback() {
        prepareCreate();
        doThrow(new IllegalStateException("outbox unavailable")).when(eventPublisher)
                .publish(any(), any(), any(), any());

        assertThatThrownBy(() -> claimService.create(product.getId(), "Не включается", "Описание", "client"))
                .isInstanceOf(IllegalStateException.class).hasMessage("outbox unavailable");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void create_WhenIssueTypeIsBlank_ThrowsException(String issueType) {
        assertThatThrownBy(() -> claimService.create(product.getId(), issueType, "Описание", "client"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("тип неисправности");
    }

    @Test
    void create_WhenIssueTypeIsInactive_ThrowsException() {
        IssueTypeEntity inactive = new IssueTypeEntity();
        inactive.setName("Не включается");
        inactive.setActive(false);
        when(issueTypeRepository.findByNameIgnoreCase("Не включается")).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> claimService.create(product.getId(), "Не включается", "Описание", "client"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("активный тип");
    }

    @Test
    void changeStatus_WhenTransitionIsForbidden_ThrowsException() {
        assertThatThrownBy(() -> claimService.changeStatus(claim.getId(), ClaimStatus.REPAIR, "operator", ""))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("запрещён");
    }

    @Test
    void changeStatus_WhenStatusIsUnchanged_ThrowsException() {
        assertThatThrownBy(() -> claimService.changeStatus(claim.getId(), ClaimStatus.CHECKING, "operator", ""))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("новый статус");
    }

    @Test
    void changeStatus_WhenStatusIsNull_ThrowsException() {
        assertThatThrownBy(() -> claimService.changeStatus(claim.getId(), null, "operator", ""))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("новый статус");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void changeStatus_WhenRejectionCommentIsBlank_ThrowsException(String comment) {
        assertThatThrownBy(() -> claimService.changeStatus(claim.getId(), ClaimStatus.REJECTED, "operator", comment))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("комментарий");
    }

    @Test
    void changeStatus_WhenRejectedWithComment_StoresClosedAt() {
        Claim result = claimService.changeStatus(claim.getId(), ClaimStatus.REJECTED, "operator", "Причина отказа");

        assertThat(result.getStatus()).isEqualTo(ClaimStatus.REJECTED);
        assertThat(result.getClosedAt()).isNotNull();
    }

    @Test
    void changeStatus_WhenCancelledWithComment_StoresClosedAt() {
        Claim result = claimService.changeStatus(claim.getId(), ClaimStatus.CANCELLED, "client", "Отмена клиентом");

        assertThat(result.getStatus()).isEqualTo(ClaimStatus.CANCELLED);
        assertThat(result.getClosedAt()).isNotNull();
    }

    @Test
    void changeStatus_WhenDiagnosticsHasNoRepairCase_ThrowsException() {
        claim.setStatus(ClaimStatus.DIAGNOSTICS);
        when(repairClient.getByClaim(claim.getId())).thenReturn(null);

        assertThatThrownBy(() -> claimService.changeStatus(claim.getId(), ClaimStatus.REPAIR, "operator", "Начать"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ремонтный кейс");
    }

    @Test
    void changeStatus_WhenDiagnosisIsMissing_ThrowsException() {
        claim.setStatus(ClaimStatus.DIAGNOSTICS);
        when(repairClient.getByClaim(claim.getId())).thenReturn(new RepairCase());

        assertThatThrownBy(() -> claimService.changeStatus(claim.getId(), ClaimStatus.REPAIR, "operator", "Начать"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("диагноз");
    }

    @Test
    void changeStatus_WhenDiagnosisExists_MovesToRepair() {
        claim.setStatus(ClaimStatus.DIAGNOSTICS);
        RepairCase repair = new RepairCase();
        repair.setDiagnosis("Неисправен блок питания");
        when(repairClient.getByClaim(claim.getId())).thenReturn(repair);

        Claim result = claimService.changeStatus(claim.getId(), ClaimStatus.REPAIR, "system", "Диагностика завершена");

        assertThat(result.getStatus()).isEqualTo(ClaimStatus.REPAIR);
    }

    @Test
    void changeStatus_WhenRepairCaseIsMissing_ThrowsException() {
        claim.setStatus(ClaimStatus.REPAIR);
        when(repairClient.getByClaim(claim.getId())).thenReturn(null);

        assertThatThrownBy(() -> claimService.changeStatus(claim.getId(), ClaimStatus.TESTING, "engineer", "Готово"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ремонтный кейс");
    }

    @Test
    void changeStatus_WhenRepairResultIsMissing_ThrowsException() {
        claim.setStatus(ClaimStatus.REPAIR);
        when(repairClient.getByClaim(claim.getId())).thenReturn(new RepairCase());

        assertThatThrownBy(() -> claimService.changeStatus(claim.getId(), ClaimStatus.TESTING, "engineer", "Готово"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("результата");
    }

    @Test
    void changeStatus_WhenRepairResultExists_MovesToTesting() {
        claim.setStatus(ClaimStatus.REPAIR);
        RepairCase repair = new RepairCase();
        repair.setResult(RepairResult.REPAIRED);
        when(repairClient.getByClaim(claim.getId())).thenReturn(repair);

        Claim result = claimService.changeStatus(claim.getId(), ClaimStatus.TESTING, "engineer", "Ремонт завершён");

        assertThat(result.getStatus()).isEqualTo(ClaimStatus.TESTING);
    }

    @Test
    void get_WhenClaimDoesNotExist_ThrowsNotFoundException() {
        UUID missingId = UUID.randomUUID();
        when(claimRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> claimService.get(missingId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("не найдена");
    }

    @Test
    void history_WhenEntriesDoNotExist_ReturnsEmptyList() {
        when(statusLogRepository.findByClaimIdOrderByChangedAtAsc(claim.getId())).thenReturn(List.of());

        var result = claimService.history(claim.getId());

        assertThat(result).isEmpty();
    }

    @Test
    void isSlaBreached_WhenDurationEqualsLimit_ReturnsFalse() {
        Claim dto = claimWithDurationHours(72, 0);

        boolean result = claimService.isSlaBreached(dto, 72);

        assertThat(result).isFalse();
    }

    @Test
    void slaIsBreachedOneSecondAfterDeadline() {
        Claim dto = claimWithDurationHours(72, 0);
        dto.setClosedAt(dto.getClosedAt().plusSeconds(1));
        assertThat(claimService.isSlaBreached(dto, 72)).isTrue();
    }

    @Test
    void isSlaBreached_WhenDurationExceedsLimit_ReturnsTrue() {
        Claim dto = claimWithDurationHours(72, 1);

        boolean result = claimService.isSlaBreached(dto, 72);

        assertThat(result).isTrue();
    }

    private ClaimEntity prepareCreate() {
        ClaimEntity created = new ClaimEntity();
        created.setProductId(product.getId());
        created.setCustomerId(product.getCustomerId());
        created.setIssueType("Не включается");
        created.setWarranty(true);
        created.setWarrantyReason("Гарантия активна");
        created.setStatus(ClaimStatus.NEW);
        when(claimRepository.save(any())).thenAnswer(invocation -> {
            ClaimEntity entity = invocation.getArgument(0);
            if (entity.getId() == null) entity.setId(claim.getId());
            return entity;
        });
        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(created));
        return created;
    }

    private Claim claimWithDurationHours(int hours, int extraMinutes) {
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 0, 0);
        Claim dto = new Claim();
        dto.setCreatedAt(createdAt);
        dto.setClosedAt(createdAt.plusHours(hours).plusMinutes(extraMinutes));
        return dto;
    }
}
