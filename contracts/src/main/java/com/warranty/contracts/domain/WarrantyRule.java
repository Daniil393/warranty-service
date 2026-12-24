package com.warranty.contracts.domain;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Arrays;
import java.util.UUID;

public class WarrantyRule {
    private UUID id;
    @NotBlank(message = "Укажите категорию")
    @Size(max = 255)
    private String modelCategory;
    @NotNull(message = "Укажите срок гарантии")
    @Min(value = 1, message = "Срок должен быть не меньше 1 месяца")
    @Max(value = 120, message = "Срок не должен превышать 120 месяцев")
    private Integer warrantyMonths;
    @Size(max = 2000)
    private String excludedIssues;

    public WarrantyRule() {
    }

    public WarrantyRule(String modelCategory, Integer warrantyMonths, String excludedIssues) {
        this.modelCategory = modelCategory;
        this.warrantyMonths = warrantyMonths;
        this.excludedIssues = excludedIssues;
    }

    public boolean excludes(String issueType) {
        if (excludedIssues == null || excludedIssues.isBlank() || issueType == null) {
            return false;
        }
        return Arrays.stream(excludedIssues.split("[,;\\n]"))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .anyMatch(value -> value.equalsIgnoreCase(issueType.trim()));
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getModelCategory() { return modelCategory; }
    public void setModelCategory(String modelCategory) { this.modelCategory = modelCategory; }
    public Integer getWarrantyMonths() { return warrantyMonths; }
    public void setWarrantyMonths(Integer warrantyMonths) { this.warrantyMonths = warrantyMonths; }
    public String getExcludedIssues() { return excludedIssues; }
    public void setExcludedIssues(String excludedIssues) { this.excludedIssues = excludedIssues; }
}
