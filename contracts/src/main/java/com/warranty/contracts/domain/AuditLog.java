package com.warranty.contracts.domain;

import java.time.LocalDateTime;
import java.util.UUID;

public class AuditLog {
    private UUID id;
    private LocalDateTime createdAt;
    private AuditLevel level;
    private String module;
    private String action;
    private String entityType;
    private String entityId;
    private String actor;
    private Role actorRole;
    private String details;

    public AuditLog() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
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
