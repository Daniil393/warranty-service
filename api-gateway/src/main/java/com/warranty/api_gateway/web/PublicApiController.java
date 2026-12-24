package com.warranty.api_gateway.web;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.service.BusinessException;
import com.warranty.api_gateway.service.ClaimService;
import com.warranty.contracts.service.NotFoundException;
import com.warranty.api_gateway.service.ProductService;
import com.warranty.contracts.service.WarrantyAssessment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/public")
public class PublicApiController {
    private final ProductService productService;
    private final ClaimService claimService;

    public PublicApiController(ProductService productService, ClaimService claimService) {
        this.productService = productService;
        this.claimService = claimService;
    }

    @GetMapping("/warranty/check")
    public WarrantyAssessment checkWarranty(@RequestParam String serial) {
        return productService.check(serial);
    }

    @GetMapping("/claims/{id}/status")
    public PublicClaimStatus claimStatus(@PathVariable UUID id) {
        Claim claim = claimService.get(id);
        return new PublicClaimStatus(claim.getId(), claim.getStatus(), claim.getStatus().getLabel());
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(NotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Map<String, String>> badRequest(BusinessException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }

    public record PublicClaimStatus(UUID id, ClaimStatus status, String statusLabel) {}
}
