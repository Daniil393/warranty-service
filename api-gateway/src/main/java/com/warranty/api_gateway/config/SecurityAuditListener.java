package com.warranty.api_gateway.config;

import com.warranty.contracts.domain.UserAccount;
import com.warranty.support.service.AuditService;
import com.warranty.api_gateway.service.UserService;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

@Component
public class SecurityAuditListener {
    private final AuditService auditService;
    private final UserService userService;

    public SecurityAuditListener(AuditService auditService, UserService userService) {
        this.auditService = auditService;
        this.userService = userService;
    }

    @EventListener
    public void authenticationSuccess(AuthenticationSuccessEvent event) {
        UserAccount account = userService.getByUsername(event.getAuthentication().getName());
        auditService.info("Security", "LOGIN", "UserAccount", account.getId(), "Вход выполнен");
    }

    @EventListener
    public void authenticationFailure(AbstractAuthenticationFailureEvent event) {
        auditService.warning("Security", "LOGIN_FAILED", "UserAccount", null, "Неуспешная попытка входа");
    }
}
