package com.warranty.claims_service.patterns;

import com.warranty.claims_service.persistence.ClaimEntity;
import com.warranty.contracts.domain.Product;
import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.service.WarrantyAssessment;

public final class ClaimBuilder {
    private Product product;
    private String issueType;
    private String description;
    private WarrantyAssessment assessment;

    public ClaimBuilder product(Product product) { this.product = product; return this; }
    public ClaimBuilder issueType(String issueType) { this.issueType = issueType; return this; }
    public ClaimBuilder description(String description) { this.description = description; return this; }
    public ClaimBuilder warrantyDecision(WarrantyAssessment assessment) { this.assessment = assessment; return this; }

    public ClaimEntity build() {
        if (product == null || issueType == null || assessment == null) {
            throw new BusinessException("Недостаточно данных для создания заявки");
        }
        ClaimEntity claim = new ClaimEntity();
        claim.setProductId(product.getId());
        claim.setCustomerId(product.getCustomerId());
        claim.setIssueType(issueType.trim());
        claim.setDescription(description == null ? null : description.trim());
        claim.setWarranty(assessment.warranty());
        claim.setWarrantyReason(assessment.reason());
        return claim;
    }
}
