package com.warranty.document_service.service;

import com.warranty.support.service.AuditService;
import com.warranty.document_service.persistence.DocumentEntity;
import com.warranty.document_service.repository.DocumentRepository;
import com.warranty.document_service.storage.DocumentStorage;
import com.warranty.contracts.domain.Document;
import com.warranty.contracts.domain.DocumentType;
import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.service.NotFoundException;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class DocumentService {
    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "application/pdf");
    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", ".jpg", "image/png", ".png", "application/pdf", ".pdf");

    private final DocumentStorage documentStorage;
    private final DocumentRepository documentRepository;
    private final WarrantyClient warrantyClient;
    private final ClaimsClient claimsClient;
    private final AuditService auditService;

    public DocumentService(DocumentStorage documentStorage, DocumentRepository documentRepository,
                           WarrantyClient warrantyClient, ClaimsClient claimsClient, AuditService auditService) {
        this.documentStorage = documentStorage;
        this.documentRepository = documentRepository;
        this.warrantyClient = warrantyClient;
        this.claimsClient = claimsClient;
        this.auditService = auditService;
    }

    @Transactional
    public Document upload(MultipartFile file, DocumentType type, UUID productId, UUID claimId, String actor) {
        validateFile(file);
        if ((productId == null) == (claimId == null)) {
            throw new BusinessException("Документ должен быть связан ровно с одним товаром или заявкой");
        }
        if (type == null) throw new BusinessException("Выберите тип документа");
        if (productId != null) {
            if (type != DocumentType.RECEIPT) throw new BusinessException("К товару можно приложить только чек");
            warrantyClient.getProduct(productId);
        } else {
            if (type == DocumentType.RECEIPT) throw new BusinessException("Чек нужно приложить к товару");
            claimsClient.getClaim(claimId);
        }

        DocumentEntity document = new DocumentEntity();
        document.setType(type);
        document.setProductId(productId);
        document.setClaimId(claimId);
        document.setUploadedBy(actor);
        document.setFileSize(file.getSize());
        document.setMimeType(file.getContentType());
        document.setOriginalFileName(originalName(file));
        String storedName = null;
        try {
            try (InputStream input = file.getInputStream()) {
                storedName = documentStorage.store(input, EXTENSIONS.get(file.getContentType()));
            }
            document.setStoredName(storedName);
            Document saved = toDto(documentRepository.save(document));
            if (productId != null) warrantyClient.verify(productId);
            auditService.info("Document", "UPLOAD", "Document", saved.getId(), "Загружен документ типа " + type);
            return saved;
        } catch (IOException exception) {
            deleteAfterFailure(storedName);
            auditService.error("Document", "UPLOAD_ERROR", "Document", null, "Не удалось сохранить файл");
            throw new BusinessException("Не удалось сохранить файл", exception);
        } catch (RuntimeException exception) {
            deleteAfterFailure(storedName);
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public Document get(UUID id) { return toDto(entity(id)); }

    public Resource load(Document document) { return documentStorage.load(document.getStoredName()); }

    @Transactional(readOnly = true)
    public List<Document> forObjects(List<UUID> products, List<UUID> claims) {
        return documentRepository.findByProductIdInOrClaimIdInOrderByUploadedAtDesc(products, claims)
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<Document> forClaim(UUID claimId) {
        return documentRepository.findByClaimIdOrderByUploadedAtDesc(claimId).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<Document> forProduct(UUID productId) {
        return documentRepository.findByProductIdOrderByUploadedAtDesc(productId).stream().map(this::toDto).toList();
    }

    @Transactional
    public void delete(UUID id) {
        DocumentEntity document = entity(id);
        documentRepository.delete(document);
        deleteFile(document.getStoredName());
        auditService.info("Document", "DELETE", "Document", id, "Удалён документ");
    }

    @Transactional
    public void deleteAllForProduct(UUID productId) {
        deleteAll(documentRepository.findByProductIdOrderByUploadedAtDesc(productId));
    }

    @Transactional
    public void deleteAllForClaim(UUID claimId) {
        deleteAll(documentRepository.findByClaimIdOrderByUploadedAtDesc(claimId));
    }

    private void deleteAll(List<DocumentEntity> documents) {
        documentRepository.deleteAll(documents);
        documents.forEach(document -> deleteFile(document.getStoredName()));
    }

    private DocumentEntity entity(UUID id) {
        return documentRepository.findById(id).orElseThrow(() -> new NotFoundException("Документ не найден"));
    }

    private Document toDto(DocumentEntity entity) {
        Document dto = new Document();
        dto.setId(entity.getId());
        dto.setClaimId(entity.getClaimId());
        dto.setProductId(entity.getProductId());
        dto.setType(entity.getType());
        dto.setOriginalFileName(entity.getOriginalFileName());
        dto.setStoredName(entity.getStoredName());
        dto.setUploadedBy(entity.getUploadedBy());
        dto.setUploadedAt(entity.getUploadedAt());
        dto.setFileSize(entity.getFileSize());
        dto.setMimeType(entity.getMimeType());
        return dto;
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BusinessException("Выберите непустой файл");
        if (file.getSize() > MAX_FILE_SIZE) throw new BusinessException("Размер файла не должен превышать 5 МБ");
        if (file.getContentType() == null || !ALLOWED_TYPES.contains(file.getContentType())) {
            throw new BusinessException("Разрешены только JPG, PNG и PDF");
        }
    }

    private String originalName(MultipartFile file) {
        String name = StringUtils.cleanPath(file.getOriginalFilename() == null ? "document" : file.getOriginalFilename());
        name = name.replaceAll("[\\p{Cntrl}]", "_");
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }

    private void deleteFile(String storedName) {
        try {
            documentStorage.delete(storedName);
        } catch (IOException exception) {
            auditService.warning("Document", "FILE_DELETE_ERROR", "Document", null, "Файл не удалён из хранилища");
        }
    }

    private void deleteAfterFailure(String storedName) {
        if (storedName != null) deleteFile(storedName);
    }
}
