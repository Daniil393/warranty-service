package com.warranty.claims_service.service;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.Engineer;
import com.warranty.contracts.domain.Product;
import com.warranty.contracts.domain.RepairCase;
import com.warranty.support.service.AuditService;
import com.warranty.contracts.service.ReportData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportServiceTest {
    @Test
    void evaluatesSlaBeforeRoundingDisplayedHours() {
        ClaimService claims = mock(ClaimService.class);
        Claim claim = new Claim();
        claim.setId(UUID.randomUUID());
        claim.setStatus(ClaimStatus.CLOSED);
        claim.setProduct(new Product());
        LocalDate day = LocalDate.of(2026, 1, 1);
        claim.setCreatedAt(day.atStartOfDay());
        claim.setClosedAt(claim.getCreatedAt().plusHours(72).plusSeconds(1));
        when(claims.list(null, null, null, null)).thenReturn(List.of(claim));
        var report = new ReportService(claims, mock(RepairClient.class), mock(AuditService.class), 72);
        assertThat(report.build(day, day).slaMetCount()).isZero();
        claim.setClosedAt(claim.getCreatedAt().plusHours(72));
        assertThat(report.build(day, day).slaMetCount()).isOne();
    }

    @Test
    void reportIncludesRejectedNonWarrantyClaimsAndExportsExcel() {
        ClaimService claimService = mock(ClaimService.class);
        RepairClient repairClient = mock(RepairClient.class);
        Product product = new Product();
        product.setId(UUID.randomUUID());
        product.setModel("DemoBook X15");
        Claim claim = new Claim();
        claim.setId(UUID.randomUUID());
        claim.setProduct(product);
        claim.setIssueType("Не включается");
        claim.setStatus(ClaimStatus.REJECTED);
        claim.setWarranty(false);
        LocalDate today = LocalDate.now();
        claim.setCreatedAt(today.atTime(10, 0));
        claim.setClosedAt(today.atTime(12, 0));
        Engineer engineer = new Engineer("Алексей Смирнов", "СЦ «Пермь-Центр»", null);
        RepairCase repair = new RepairCase();
        repair.setId(UUID.randomUUID());
        repair.setClaimId(claim.getId());
        repair.setEngineer(engineer);
        repair.setCost(new BigDecimal("1000.00"));
        when(claimService.list(null, null, null, null)).thenReturn(List.of(claim));
        when(repairClient.list(null)).thenReturn(List.of(repair));
        when(repairClient.parts(repair.getId())).thenReturn(List.of());
        ReportService service = new ReportService(claimService, repairClient, mock(AuditService.class), 72);

        ReportData data = service.build(today, today);

        assertThat(data.totalWarrantyClaims()).isEqualTo(1);
        assertThat(data.failureRows()).singleElement().satisfies(row -> {
            assertThat(row.count()).isEqualTo(1);
            assertThat(row.rejected()).isEqualTo(1);
        });
        assertThat(data.expenseRows()).singleElement();
        assertThat(service.export(data)).startsWith(new byte[]{'P', 'K'});
    }
}
