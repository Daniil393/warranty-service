package com.warranty.customer_service.persistence;

import com.warranty.contracts.domain.AuditLevel;
import com.warranty.contracts.domain.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "audit_logs")
public class AuditLogEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AuditLevel level;
    @Column(nullable = false, length = 100)
    private String module;
    @Column(nullable = false, length = 100)
    private String action;
    @Column(nullable = false, length = 100)
    private String entityType;
    @Column(length = 36)
    private String entityId;
    @Column(nullable = false, length = 100)
    private String actor;
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private Role actorRole;
    @Column(length = 2000)
    private String details;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public AuditLevel getLevel() { return level; }
    public void setLevel(AuditLevel level) { this.level = level; }
    public String getModule() { return module; }
    public void setModule(String module) { this.module = module; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }
    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }
    public String getActor() { return actor; }
    public void setActor(String actor) { this.actor = actor; }
    public Role getActorRole() { return actorRole; }
    public void setActorRole(Role actorRole) { this.actorRole = actorRole; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
}
