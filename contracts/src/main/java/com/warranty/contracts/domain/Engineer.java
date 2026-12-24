package com.warranty.contracts.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public class Engineer {
    private UUID id;
    private UUID userId;
    @NotBlank(message = "Укажите ФИО инженера")
    @Size(max = 255)
    private String fullName;
    @NotBlank(message = "Укажите сервисный центр")
    @Size(max = 255)
    private String serviceCenter;
    @Size(max = 255)
    private String specialization;

    public Engineer() {
    }

    public Engineer(String fullName, String serviceCenter, String specialization) {
        this.fullName = fullName;
        this.serviceCenter = serviceCenter;
        this.specialization = specialization;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getServiceCenter() { return serviceCenter; }
    public void setServiceCenter(String serviceCenter) { this.serviceCenter = serviceCenter; }
    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }
}
