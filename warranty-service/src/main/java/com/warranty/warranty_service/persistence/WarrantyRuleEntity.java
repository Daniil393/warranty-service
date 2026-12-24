package com.warranty.warranty_service.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "warranty_rules")
public class WarrantyRuleEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, unique = true)
    private String modelCategory;
    @Column(nullable = false)
    private Integer warrantyMonths;
    @Column(length = 2000)
    private String excludedIssues;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getModelCategory() { return modelCategory; }
    public void setModelCategory(String modelCategory) { this.modelCategory = modelCategory; }
    public Integer getWarrantyMonths() { return warrantyMonths; }
    public void setWarrantyMonths(Integer warrantyMonths) { this.warrantyMonths = warrantyMonths; }
    public String getExcludedIssues() { return excludedIssues; }
    public void setExcludedIssues(String excludedIssues) { this.excludedIssues = excludedIssues; }
}
