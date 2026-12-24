package com.warranty.api_gateway.service;

import com.warranty.contracts.domain.DocumentType;
import com.warranty.contracts.domain.Product;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
public class ProductRegistrationService {
    private final ProductService productService;
    private final DocumentService documentService;

    public ProductRegistrationService(ProductService productService, DocumentService documentService) {
        this.productService = productService;
        this.documentService = documentService;
    }

    public Product register(Product product, UUID customerId, UUID ruleId, MultipartFile receipt, String actor) {
        boolean hasReceipt = receipt != null && !receipt.isEmpty();
        Product saved = productService.create(product, customerId, ruleId, hasReceipt);
        if (hasReceipt) {
            try {
                documentService.upload(receipt, DocumentType.RECEIPT, saved.getId(), null, actor);
            } catch (RuntimeException exception) {
                try {
                    productService.delete(saved.getId());
                } catch (RuntimeException cleanupException) {
                    exception.addSuppressed(cleanupException);
                }
                throw exception;
            }
        }
        return saved;
    }
}
