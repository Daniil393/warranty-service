package com.warranty.repair_service.service;

import com.warranty.repair_service.persistence.EngineerEntity;
import com.warranty.repair_service.persistence.RepairCaseEntity;
import com.warranty.repair_service.repository.EngineerRepository;
import com.warranty.repair_service.repository.PartOrderRepository;
import com.warranty.repair_service.repository.RepairCaseRepository;
import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.RepairResult;
import com.warranty.support.service.AuditService;
import com.warranty.contracts.service.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RepairServiceTest {
    private RepairCaseRepository repairRepository;
    private ClaimsClient claimsClient;
    private RepairService repairService;
    private RepairCaseEntity repair;
    private Claim claim;

    @BeforeEach
    void setUp() {
        repairRepository = mock(RepairCaseRepository.class);
        EngineerRepository engineerRepository = mock(EngineerRepository.class);
        PartOrderRepository partOrderRepository = mock(PartOrderRepository.class);
        claimsClient = mock(ClaimsClient.class);
        AuditService auditService = mock(AuditService.class);
        repairService = new RepairService(repairRepository, engineerRepository, partOrderRepository, claimsClient, auditService);

        EngineerEntity engineer = new EngineerEntity();
        engineer.setId(UUID.randomUUID());
        engineer.setFullName("Алексей Смирнов");
        engineer.setServiceCenter("СЦ «Пермь-Центр»");
        claim = new Claim();
        claim.setId(UUID.randomUUID());
        claim.setStatus(ClaimStatus.DIAGNOSTICS);
        claim.setAssignedEngineerId(engineer.getId());
        repair = new RepairCaseEntity();
        repair.setId(UUID.randomUUID());
        repair.setClaimId(claim.getId());
        repair.setEngineer(engineer);
        when(claimsClient.get(claim.getId())).thenReturn(claim);
        when(engineerRepository.findById(engineer.getId())).thenReturn(Optional.of(engineer));
        when(repairRepository.findById(repair.getId())).thenReturn(Optional.of(repair));
        when(repairRepository.saveAndFlush(repair)).thenReturn(repair);
        when(repairRepository.findByClaimId(claim.getId())).thenReturn(Optional.empty());
        when(repairRepository.saveAndFlush(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(repairRepository.save(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void onlyAssignedEngineerCreatesCaseDuringDiagnostics() {
        var created = repairService.create(claim.getId(), repair.getEngineer().getId());
        assertThat(created.getClaimId()).isEqualTo(claim.getId());

        claim.setStatus(ClaimStatus.REPAIR);
        assertThatThrownBy(() -> repairService.create(claim.getId(), repair.getEngineer().getId()))
                .isInstanceOf(BusinessException.class);

        claim.setStatus(ClaimStatus.TESTING);
        assertThatThrownBy(() -> repairService.create(claim.getId(), repair.getEngineer().getId()))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void diagnosisChangesStatusAndResultIsMandatory() {
        repairService.saveDiagnosis(repair.getId(), "Неисправен блок питания");
        verify(claimsClient).changeStatus(claim.getId(), ClaimStatus.REPAIR, "system", "Диагностика завершена");

        claim.setStatus(ClaimStatus.REPAIR);
        assertThatThrownBy(() -> repairService.complete(repair.getId(), "Замена", null, BigDecimal.TEN))
                .isInstanceOf(BusinessException.class).hasMessageContaining("результат");

        repairService.complete(repair.getId(), "Замена", RepairResult.REPAIRED, BigDecimal.TEN);
        assertThat(repair.getResult()).isEqualTo(RepairResult.REPAIRED);
        assertThat(repair.getFinishedAt()).isNotNull();
    }
}
