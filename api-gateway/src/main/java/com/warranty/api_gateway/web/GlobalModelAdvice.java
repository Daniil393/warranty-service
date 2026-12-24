package com.warranty.api_gateway.web;

import com.warranty.contracts.domain.Customer;
import com.warranty.contracts.domain.UserAccount;
import com.warranty.api_gateway.service.UserService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAdvice {
    private final UserService userService;

    public GlobalModelAdvice(UserService userService) {
        this.userService = userService;
    }

    @ModelAttribute("phonePattern")
    public String phonePattern() {
        return Customer.PHONE_PATTERN;
    }

    @ModelAttribute("currentAccount")
    public UserAccount currentAccount(Authentication authentication) {
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken || !authentication.isAuthenticated()) {
            return null;
        }
        var user = userService.getByUsername(authentication.getName());
        if (!user.isEnabled() || authentication.getAuthorities().stream()
                .noneMatch(grant -> grant.getAuthority().equals("ROLE_"+user.getRole().name()))) {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
            throw new org.springframework.security.access.AccessDeniedException("Доступ изменился. Войдите заново.");
        }
        return user;
    }
}
