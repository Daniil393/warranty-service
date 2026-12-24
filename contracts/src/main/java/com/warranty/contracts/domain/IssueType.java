package com.warranty.contracts.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public class IssueType {
    private UUID id;
    @NotBlank(message = "Укажите название неисправности")
    @Size(max = 100)
    private String name;
    @Size(max = 1000)
    private String description;
    private boolean active = true;

    public IssueType() {
    }

    public IssueType(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
