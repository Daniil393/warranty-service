package com.warranty.customer_service.service;

import com.warranty.customer_service.persistence.AuditLogEntity;
import com.warranty.customer_service.repository.AuditLogRepository;
import com.warranty.customer_service.repository.UserAccountRepository;
import com.warranty.contracts.domain.AuditLevel;
import com.warranty.contracts.domain.AuditLog;
import com.warranty.contracts.domain.Role;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class AuditService {
    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private final AuditLogRepository auditLogRepository;
    private final UserAccountRepository userAccountRepository;

    public AuditService(AuditLogRepository auditLogRepository, UserAccountRepository userAccountRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userAccountRepository = userAccountRepository;
    }

    @Transactional
    public void info(String module, String action, String entityType, UUID entityId, String details) {
        write(AuditLevel.INFO, module, action, entityType, entityId, details);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void warning(String module, String action, String entityType, UUID entityId, String details) {
        write(AuditLevel.WARNING, module, action, entityType, entityId, details);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void error(String module, String action, String entityType, UUID entityId, String details) {
        write(AuditLevel.ERROR, module, action, entityType, entityId, details);
    }

    @Transactional
    public AuditLog record(AuditLog data) {
        AuditLogEntity entity = new AuditLogEntity();
        entity.setLevel(data.getLevel());
        entity.setModule(data.getModule());
        entity.setAction(data.getAction());
        entity.setEntityType(data.getEntityType());
        entity.setEntityId(data.getEntityId());
        entity.setActor(data.getActor() == null ? "system" : data.getActor());
        entity.setActorRole(data.getActorRole());
        entity.setDetails(data.getDetails());
        return toDto(auditLogRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<AuditLog> list() {
        return auditLogRepository.findTop300ByOrderByCreatedAtDesc().stream().map(this::toDto).toList();
    }

    @Transactional
    public void cleanup() {
        auditLogRepository.deleteByCreatedAtBefore(LocalDateTime.now().minusYears(1));
    }

    private void write(AuditLevel level, String module, String action, String entityType, UUID entityId, String details) {
        String actor = currentActor();
        Role role = userAccountRepository.findByUsernameIgnoreCase(actor).map(UserAccountEntityMapping::role).orElse(null);
        AuditLog data = new AuditLog();
        data.setLevel(level);
        data.setModule(module);
        data.setAction(action);
        data.setEntityType(entityType);
        data.setEntityId(entityId == null ? null : entityId.toString());
        data.setActor(actor);
        data.setActorRole(role);
        data.setDetails(details);
        record(data);
        if (level == AuditLevel.ERROR) log.error("{} {} {}: {}", module, action, entityId, details);
        else if (level == AuditLevel.WARNING) log.warn("{} {} {}: {}", module, action, entityId, details);
        else log.info("{} {} {}: {}", module, action, entityId, details);
    }

    private String currentActor() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String actor = request.getHeader("X-User");
            if (actor != null && !actor.isBlank()) return actor;
        }
        return "system";
    }

    private AuditLog toDto(AuditLogEntity entity) {
        AuditLog dto = new AuditLog();
        dto.setId(entity.getId());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setLevel(entity.getLevel());
        dto.setModule(entity.getModule());
        dto.setAction(entity.getAction());
        dto.setEntityType(entity.getEntityType());
        dto.setEntityId(entity.getEntityId());
        dto.setActor(entity.getActor());
        dto.setActorRole(entity.getActorRole());
        dto.setDetails(entity.getDetails());
        return dto;
    }

    private static final class UserAccountEntityMapping {
        private static Role role(com.warranty.customer_service.persistence.UserAccountEntity entity) {
            return entity.getRole();
        }
    }
}
