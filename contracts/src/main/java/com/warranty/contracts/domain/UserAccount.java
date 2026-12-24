package com.warranty.contracts.domain;

import java.time.LocalDateTime;
import java.util.UUID;

public class UserAccount {
    private UUID id;
    private String username;
    private String passwordHash;
    private String fullName;
    private Role role;
    private UUID customerId;
    private Customer customer;
    private UUID engineerId;
    private Engineer engineer;
    private boolean enabled = true;
    private LocalDateTime createdAt;

    public UserAccount() {
    }

    public UserAccount(String username, String passwordHash, String fullName, Role role) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
    }

    private Long sessionVersion;
    public Long getSessionVersion() { return sessionVersion; }
    public void setSessionVersion(Long value) { sessionVersion = value; }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) {
        this.customer = customer;
        this.customerId = customer == null ? null : customer.getId();
    }
    public UUID getEngineerId() { return engineerId; }
    public void setEngineerId(UUID engineerId) { this.engineerId = engineerId; }
    public Engineer getEngineer() { return engineer; }
    public void setEngineer(Engineer engineer) {
        this.engineer = engineer;
        // Customer Service передаёт идентификатор отдельно от необязательной карточки.
        if (engineer != null) this.engineerId = engineer.getId();
    }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
