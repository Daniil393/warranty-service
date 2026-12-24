package com.warranty.support.service;

import com.warranty.contracts.domain.AuditLevel;
import com.warranty.contracts.domain.AuditLog;
import com.warranty.contracts.domain.Role;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.UUID;

public class AuditService {
    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private final RestClient client;

    public AuditService(String customerServiceUrl) {
        this.client = RestClients.create(customerServiceUrl);
    }

    public void info(String module, String action, String entityType, UUID entityId, String details) {
        write(AuditLevel.INFO, module, action, entityType, entityId, details);
    }

    public void warning(String module, String action, String entityType, UUID entityId, String details) {
        write(AuditLevel.WARNING, module, action, entityType, entityId, details);
    }

    public void error(String module, String action, String entityType, UUID entityId, String details) {
        write(AuditLevel.ERROR, module, action, entityType, entityId, details);
    }

    public List<AuditLog> list() {
        return client.get().uri("/audit").retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public void cleanup() {
    }

    private void write(AuditLevel level, String module, String action, String entityType, UUID entityId, String details) {
        AuditLog entry = new AuditLog();
        entry.setLevel(level);
        entry.setModule(module);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId == null ? null : entityId.toString());
        entry.setActor(currentActor());
        entry.setActorRole(currentRole());
        entry.setDetails(details);
        try {
            client.post().uri("/audit").body(entry).retrieve().body(AuditLog.class);
        } catch (RestClientException exception) {
            log.warn("Audit service is unavailable: {}", exception.getMessage());
        }
        if (level == AuditLevel.ERROR) log.error("{} {} {}: {}", module, action, entityId, details);
        else if (level == AuditLevel.WARNING) log.warn("{} {} {}: {}", module, action, entityId, details);
        else log.info("{} {} {}: {}", module, action, entityId, details);
    }

    private String currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) return authentication.getName();
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String actor = request.getHeader("X-User");
            if (actor != null && !actor.isBlank()) return actor;
        }
        return "system";
    }

    private Role currentRole() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null) {
            return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                    .filter(value -> value.startsWith("ROLE_")).map(value -> value.substring(5))
                    .filter(this::isRole).map(Role::valueOf).findFirst().orElse(null);
        }
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            String role = attributes.getRequest().getHeader("X-User-Role");
            if (isRole(role)) return Role.valueOf(role);
        }
        return null;
    }

    private boolean isRole(String value) {
        if (value == null) return false;
        for (Role role : Role.values()) if (role.name().equals(value)) return true;
        return false;
    }
}
