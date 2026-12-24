package com.warranty.api_gateway.service;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.Product;
import com.warranty.contracts.domain.RepairCase;
import com.warranty.contracts.domain.Role;
import com.warranty.contracts.domain.UserAccount;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AccessService {
    private final UserService userService;
    private final RepairService repairService;

    public AccessService(UserService userService, RepairService repairService) {
        this.userService = userService;
        this.repairService = repairService;
    }

    public UserAccount account(Authentication authentication) {
        UserAccount account = userService.getByUsername(authentication.getName());
        if (account.getRole() == Role.ENGINEER && account.getEngineerId() == null) {
            throw new AccessDeniedException("Учётная запись не связана с инженером");
        }
        if (account.getRole() == Role.CUSTOMER && account.getCustomerId() == null) {
            throw new AccessDeniedException("Учётная запись не связана с клиентом");
        }
        return account;
    }

    public void requireViewProduct(Authentication authentication, Product product) {
        UserAccount account = account(authentication);
        if (account.getRole() == Role.CUSTOMER
                && (account.getCustomerId() == null || !account.getCustomerId().equals(product.getCustomerId()))) {
            throw new AccessDeniedException("Нет доступа к этому товару");
        }
    }

    public void requireManageProduct(Authentication authentication, Product product) {
        UserAccount account = account(authentication);
        if (account.getRole() == Role.ADMIN || account.getRole() == Role.DEALER) return;
        throw new AccessDeniedException("Нет права изменять этот товар");
    }

    public void requireViewClaim(Authentication authentication, Claim claim) {
        UserAccount account = account(authentication);
        if (account.getRole() == Role.ADMIN || account.getRole() == Role.OPERATOR || account.getRole() == Role.MANAGER) return;
        if (account.getRole() == Role.CUSTOMER && account.getCustomerId() != null
                && account.getCustomerId().equals(claim.getCustomerId())) return;
        if (account.getRole() == Role.ENGINEER && account.getEngineerId() != null) {
            RepairCase repair = repairService.getByClaim(claim.getId());
            if (account.getEngineerId().equals(repair == null
                    ? claim.getAssignedEngineerId() : repair.getEngineerId())) return;
        }
        throw new AccessDeniedException("Нет доступа к этой заявке");
    }

    public boolean canChange(UserAccount account, Claim claim, ClaimStatus target) {
        return switch (account.getRole()) {
            case ADMIN, OPERATOR -> target == ClaimStatus.REJECTED || target == ClaimStatus.CANCELLED
                    || target == ClaimStatus.CLOSED;
            case ENGINEER -> claim.getStatus() == ClaimStatus.TESTING &&
                    (target == ClaimStatus.REPAIR || target == ClaimStatus.READY) && isAssigned(claim, account);
            case CUSTOMER -> target == ClaimStatus.CANCELLED && claim.getStatus().canCustomerCancel()
                    && account.getCustomerId().equals(claim.getCustomerId());
            default -> false;
        };
    }

    public void requireChangeStatus(Authentication authentication, Claim claim, ClaimStatus target) {
        if (!canChange(account(authentication), claim, target))
            throw new AccessDeniedException("Нет права на этот переход статуса");
    }

    public void requireViewRepair(Authentication authentication, RepairCase repair) {
        UserAccount account = account(authentication);
        if (account.getRole() == Role.ADMIN || account.getRole() == Role.OPERATOR || account.getRole() == Role.MANAGER) return;
        if (account.getRole() == Role.ENGINEER && account.getEngineerId() != null
                && account.getEngineerId().equals(repair.getEngineerId())) return;
        if (account.getRole() == Role.CUSTOMER) {
            requireViewClaim(authentication, repair.getClaim());
            return;
        }
        throw new AccessDeniedException("Нет доступа к ремонтному кейсу");
    }

    public void requireModifyRepair(Authentication authentication, RepairCase repair) {
        UserAccount account = account(authentication);
        if (repair.getClaim().getStatus() != ClaimStatus.REPAIR)
            throw new AccessDeniedException("Изменение заказа доступно только на этапе ремонта");
        if (account.getRole() == Role.ADMIN) return;
        requireEngineer(authentication, repair);
    }

    public void requireEngineer(Authentication authentication, RepairCase repair) {
        UserAccount account = account(authentication);
        if (account.getRole() != Role.ENGINEER || account.getEngineerId() == null
                || !account.getEngineerId().equals(repair.getEngineerId())) {
            throw new AccessDeniedException("Ремонт может вести только назначенный инженер");
        }
    }

    private boolean isAssigned(Claim claim, UserAccount account) {
        RepairCase repair = repairService.getByClaim(claim.getId());
        return repair != null && repair.getEngineerId().equals(account.getEngineerId());
    }
}
