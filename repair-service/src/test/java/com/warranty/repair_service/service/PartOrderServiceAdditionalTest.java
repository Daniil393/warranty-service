package com.warranty.repair_service.service;

import com.warranty.repair_service.persistence.PartOrderEntity;
import com.warranty.repair_service.persistence.RepairCaseEntity;
import com.warranty.repair_service.repository.PartOrderRepository;
import com.warranty.repair_service.repository.RepairCaseRepository;
import com.warranty.contracts.domain.Claim;
import com.warranty.support.service.AuditService;
import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.PartOrder;
import com.warranty.contracts.domain.PartStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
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

@DisplayName("unit-тесты Repair Service")
class PartOrderServiceAdditionalTest {
    private PartOrderRepository partOrderRepository;
    private PartOrderService service;
    private RepairCaseEntity repair;

    @BeforeEach
    void setUp() {
        partOrderRepository = mock(PartOrderRepository.class);
        RepairCaseRepository repairRepository = mock(RepairCaseRepository.class);
        ClaimsClient claimsClient = mock(ClaimsClient.class);
        AuditService auditService = mock(AuditService.class);
        service = new PartOrderService(partOrderRepository, repairRepository, claimsClient, auditService);

        repair = new RepairCaseEntity();
        repair.setId(UUID.randomUUID());
        repair.setClaimId(UUID.randomUUID());
        Claim claim = new Claim();
        claim.setId(repair.getClaimId());
        claim.setStatus(ClaimStatus.REPAIR);
        when(claimsClient.get(repair.getClaimId())).thenReturn(claim);
        when(repairRepository.findById(repair.getId())).thenReturn(Optional.of(repair));
        when(partOrderRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void create_WhenDataIsValidAndDateIsToday_CreatesOrderWithZeroDefaultCost() {
        LocalDate today = LocalDate.now();

        PartOrder result = service.create(repair.getId(), "Блок питания", "Поставщик", today, null);

        assertThat(result.getStatus()).isEqualTo(PartStatus.ORDERED);
        assertThat(result.getExpectedDate()).isEqualTo(today);
        assertThat(result.getCost()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void create_WhenPartNameIsNull_ThrowsException() {
        assertThatThrownBy(() -> service.create(repair.getId(), null, "Поставщик", LocalDate.now(), BigDecimal.ONE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("наименование");
        verify(partOrderRepository, never()).save(any());
    }

    @Test
    void create_WhenSupplierIsBlank_ThrowsException() {
        assertThatThrownBy(() -> service.create(repair.getId(), "Блок питания", "   ", LocalDate.now(), BigDecimal.ONE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("поставщика");
        verify(partOrderRepository, never()).save(any());
    }

    @Test
    void create_WhenExpectedDateIsYesterday_ThrowsException() {
        LocalDate yesterday = LocalDate.now().minusDays(1);

        assertThatThrownBy(() -> service.create(repair.getId(), "Блок питания", "Поставщик", yesterday, BigDecimal.ONE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("прошлом");
        verify(partOrderRepository, never()).save(any());
    }

    @Test
    void create_WhenCostIsNegative_ThrowsException() {
        BigDecimal negativeCost = new BigDecimal("-0.01");

        assertThatThrownBy(() -> service.create(repair.getId(), "Блок питания", "Поставщик", LocalDate.now(), negativeCost))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("отрицательной");
        verify(partOrderRepository, never()).save(any());
    }

    @Test
    void update_WhenOrderIsNotOrdered_ThrowsException() {
        PartOrderEntity order = orderWithStatus(PartStatus.IN_TRANSIT);
        when(partOrderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.update(order.getId(), "Деталь", "Поставщик", LocalDate.now(), BigDecimal.ONE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Заказана");
    }

    @Test
    void changeStatus_WhenNewStatusIsNull_ThrowsException() {
        PartOrderEntity order = orderWithStatus(PartStatus.ORDERED);
        when(partOrderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.changeStatus(order.getId(), null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Недопустимый переход");
    }

    @Test
    void delete_WhenPartIsReceived_ThrowsException() {
        PartOrderEntity order = orderWithStatus(PartStatus.RECEIVED);
        when(partOrderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.delete(order.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Удалить можно");
        verify(partOrderRepository, never()).delete(order);
    }

    private PartOrderEntity orderWithStatus(PartStatus status) {
        PartOrderEntity order = new PartOrderEntity();
        order.setRepairCase(repair);
        order.setStatus(status);
        return order;
    }
}
