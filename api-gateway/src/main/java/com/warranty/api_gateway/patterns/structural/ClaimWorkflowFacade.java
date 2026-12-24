package com.warranty.api_gateway.patterns.structural;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.api_gateway.service.ClaimService;
import org.springframework.stereotype.Service;

import com.warranty.api_gateway.service.AccessService;
import org.springframework.security.core.Authentication;
import java.util.UUID;

@Service
public class ClaimWorkflowFacade {
    private final ClaimService claimService;

    private final AccessService access;

    public ClaimWorkflowFacade(ClaimService claimService, AccessService access) {
        this.access = access;
        this.claimService = claimService;
    }

    public Claim changeStatus(UUID claimId, ClaimStatus status, Authentication authentication, String comment) {
        access.requireChangeStatus(authentication, claimService.get(claimId), status);
        return claimService.changeStatus(claimId, status, authentication.getName(), comment);
    }
}
