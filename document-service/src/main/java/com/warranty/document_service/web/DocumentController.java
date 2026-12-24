package com.warranty.document_service.web;

import com.warranty.document_service.service.DocumentService;
import com.warranty.contracts.domain.Document;
import com.warranty.contracts.domain.DocumentType;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
public class DocumentController {
    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping("/documents")
    public Document upload(@RequestParam MultipartFile file, @RequestParam DocumentType type,
                           @RequestParam(required = false) UUID productId,
                           @RequestParam(required = false) UUID claimId,
                           @RequestParam String actor) {
        return documentService.upload(file, type, productId, claimId, actor);
    }

    @GetMapping("/documents/{id}")
    public Document get(@PathVariable UUID id) { return documentService.get(id); }

    @GetMapping("/documents/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable UUID id) {
        Document document = documentService.get(id);
        Resource resource = documentService.load(document);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(document.getOriginalFileName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(document.getMimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentLength(document.getFileSize()).body(resource);
    }

    @PostMapping("/documents/search")
    public List<Document> search(@org.springframework.web.bind.annotation.RequestBody Scope scope) {
        return documentService.forObjects(scope.products(),scope.claims());
    }

    public record Scope(List<UUID> products, List<UUID> claims) {}

    @GetMapping("/documents")
    public List<Document> list(@RequestParam(required = false) UUID productId,
                               @RequestParam(required = false) UUID claimId) {
        if (productId != null) return documentService.forProduct(productId);
        if (claimId != null) return documentService.forClaim(claimId);
        return List.of();
    }

    @DeleteMapping("/documents/{id}")
    public void delete(@PathVariable UUID id) { documentService.delete(id); }

    @DeleteMapping("/internal/documents/product/{productId}")
    public void deleteForProduct(@PathVariable UUID productId) { documentService.deleteAllForProduct(productId); }

    @DeleteMapping("/internal/documents/claim/{claimId}")
    public void deleteForClaim(@PathVariable UUID claimId) { documentService.deleteAllForClaim(claimId); }
}
