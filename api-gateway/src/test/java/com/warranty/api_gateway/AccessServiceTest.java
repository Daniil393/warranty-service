package com.warranty.api_gateway.service;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.RepairCase;
import com.warranty.contracts.domain.Role;
import com.warranty.contracts.domain.UserAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AccessServiceTest {
    private RepairService repairService;
    private AccessService accessService;
    private Authentication authentication;
    private UserAccount account;
    private Claim claim;

    @BeforeEach
    void setUp() {
        UserService userService = mock(UserService.class);
        repairService = mock(RepairService.class);
        accessService = new AccessService(userService, repairService);
        authentication = mock(Authentication.class);
        account = new UserAccount("engineer", null, "Алексей Смирнов", Role.ENGINEER);
        account.setEngineerId(UUID.randomUUID());
        claim = new Claim();
        claim.setId(UUID.randomUUID());
        claim.setStatus(ClaimStatus.REPAIR);
        when(authentication.getName()).thenReturn("engineer");
        when(userService.getByUsername("engineer")).thenReturn(account);
    }

    @Test
    void customerCanCancelOnlyOwnClaimBeforeDiagnostics() {
        account.setRole(Role.CUSTOMER);
        account.setCustomerId(UUID.randomUUID());
        claim.setCustomerId(account.getCustomerId());
        for (ClaimStatus status : ClaimStatus.values()) {
            claim.setStatus(status);
            if (status == ClaimStatus.NEW || status == ClaimStatus.CHECKING) {
                assertThatCode(() -> accessService.requireChangeStatus(authentication, claim, ClaimStatus.CANCELLED))
                        .doesNotThrowAnyException();
            } else {
                assertThatThrownBy(() -> accessService.requireChangeStatus(authentication, claim, ClaimStatus.CANCELLED))
                        .isInstanceOf(AccessDeniedException.class);
            }
        }
        claim.setStatus(ClaimStatus.CHECKING);
        claim.setCustomerId(UUID.randomUUID());
        assertThatThrownBy(() -> accessService.requireChangeStatus(authentication, claim, ClaimStatus.CANCELLED))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void engineerNeedsAssignmentEvenBeforeCaseCreation() {
        claim.setStatus(ClaimStatus.DIAGNOSTICS);
        assertThatThrownBy(() -> accessService.requireViewClaim(authentication, claim))
                .isInstanceOf(AccessDeniedException.class);
        claim.setAssignedEngineerId(UUID.randomUUID());
        assertThatThrownBy(() -> accessService.requireViewClaim(authentication, claim))
                .isInstanceOf(AccessDeniedException.class);
        claim.setAssignedEngineerId(account.getEngineerId());

        assertThatCode(() -> accessService.requireViewClaim(authentication, claim)).doesNotThrowAnyException();
    }

    @Test
    void managerCannotChangeAnyStatus() {
        account.setRole(Role.MANAGER);
        for (var status : ClaimStatus.values()) {
            assertThatThrownBy(() -> accessService.requireChangeStatus(authentication, claim, status))
                    .isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    void engineerCanOpenAssignedRepair() {
        RepairCase repair = new RepairCase();
        repair.setEngineerId(account.getEngineerId());
        when(repairService.getByClaim(claim.getId())).thenReturn(repair);

        assertThatCode(() -> accessService.requireViewClaim(authentication, claim)).doesNotThrowAnyException();
    }

    @Test
    void engineerCannotOpenRepairAssignedToAnotherEngineer() {
        RepairCase repair = new RepairCase();
        repair.setEngineerId(UUID.randomUUID());
        when(repairService.getByClaim(claim.getId())).thenReturn(repair);

        assertThatThrownBy(() -> accessService.requireViewClaim(authentication, claim))
                .isInstanceOf(AccessDeniedException.class);
    }
}
