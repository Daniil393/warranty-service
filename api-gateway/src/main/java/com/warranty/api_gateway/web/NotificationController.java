package com.warranty.api_gateway.web;

import com.warranty.api_gateway.service.NotificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/notifications")
@PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR', 'MANAGER', 'CUSTOMER', 'ENGINEER')")
public class NotificationController {
    private final NotificationService notificationService;

    private final com.warranty.api_gateway.service.AccessService access;
    private final com.warranty.api_gateway.service.ClaimService claims;

    public NotificationController(NotificationService notificationService,
                                  com.warranty.api_gateway.service.AccessService access,
                                  com.warranty.api_gateway.service.ClaimService claims) {
        this.access = access;
        this.claims = claims;
        this.notificationService = notificationService;
    }

    @GetMapping
    public String list(Model model, org.springframework.security.core.Authentication auth) {
        var account = access.account(auth);
        if (account.getCustomerId()!=null || account.getEngineerId()!=null) {
            model.addAttribute("updates", claims.list(null, null, account.getCustomerId(), account.getEngineerId()).stream()
                    .sorted(java.util.Comparator.comparing(com.warranty.contracts.domain.Claim::getStatusChangedAt)
                            .reversed()).toList());
            return "updates";
        }
        model.addAttribute("notifications", notificationService.recent());
        return "notifications/list";
    }
}
