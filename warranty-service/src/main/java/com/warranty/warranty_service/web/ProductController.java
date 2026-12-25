package com.warranty.warranty_service.web;

import com.warranty.contracts.domain.Product;
import com.warranty.warranty_service.service.ProductService;
import com.warranty.contracts.service.WarrantyAssessment;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/products")
    public List<Product> list(@RequestParam(required = false) String query,
                              @RequestParam(required = false) UUID customerId) {
        return customerId == null ? productService.list(query) : productService.listForCustomer(customerId);
    }

    @GetMapping("/products/{id}")
    public Product get(@PathVariable UUID id) {
        return productService.get(id);
    }

    @PostMapping("/products")
    public Product create(@org.springframework.web.bind.annotation.RequestHeader("X-User") String dealer,
                          @org.springframework.web.bind.annotation.RequestHeader("X-User-Role") String role,
                          @Valid @RequestBody Product product, @RequestParam UUID customerId,
                          @RequestParam(required = false) UUID ruleId, @RequestParam(defaultValue = "false") boolean hasReceipt) {
        if (!"DEALER".equals(role) || dealer.isBlank())
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        product.setRegisteredBy(dealer);
        return productService.create(product, customerId, ruleId, hasReceipt);
    }

    @PutMapping("/products/{id}")
    public Product update(@PathVariable UUID id, @Valid @RequestBody Product product,
                          @RequestParam(required = false) UUID ruleId) {
        return productService.update(id, product, ruleId);
    }

    @PostMapping("/products/{id}/verify")
    public Product verify(@PathVariable UUID id) {
        return productService.verify(id);
    }

    @DeleteMapping("/products/{id}")
    public void delete(@PathVariable UUID id) {
        productService.delete(id);
    }

    @GetMapping("/warranty/check")
    public WarrantyAssessment check(@RequestParam String serial, @RequestParam(required = false) String issueType) {
        return productService.check(serial, issueType);
    }

    @GetMapping("/internal/products/exists")
    public boolean existsForCustomer(@RequestParam UUID customerId) {
        return productService.existsForCustomer(customerId);
    }
}
