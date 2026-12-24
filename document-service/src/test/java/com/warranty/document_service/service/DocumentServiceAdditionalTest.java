package com.warranty.document_service.service;

import com.warranty.document_service.persistence.DocumentEntity;
import com.warranty.document_service.repository.DocumentRepository;
import com.warranty.document_service.storage.DocumentStorage;
import com.warranty.contracts.domain.Claim;
import com.warranty.support.service.AuditService;
import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.domain.Document;
import com.warranty.contracts.domain.DocumentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Дополнительные unit-тесты Document Service")
class DocumentServiceAdditionalTest {
    private DocumentStorage storage;
    private DocumentRepository repository;
    private WarrantyClient warrantyClient;
    private ClaimsClient claimsClient;
    private DocumentService service;
    private MockMultipartFile validFile;

    @BeforeEach
    void setUp() {
        storage = mock(DocumentStorage.class);
        repository = mock(DocumentRepository.class);
        warrantyClient = mock(WarrantyClient.class);
        claimsClient = mock(ClaimsClient.class);
        AuditService auditService = mock(AuditService.class);
        service = new DocumentService(storage, repository, warrantyClient, claimsClient, auditService);
        validFile = new MockMultipartFile("file", "act.pdf", "application/pdf", new byte[]{1, 2, 3});
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void upload_WhenFileIsNull_ThrowsException() {
        assertThatThrownBy(() -> service.upload(null, DocumentType.RECEIPT, UUID.randomUUID(), null, "dealer"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("непустой файл");
    }

    @Test
    void upload_WhenFileIsEmpty_ThrowsException() {
        MockMultipartFile empty = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);

        assertThatThrownBy(() -> service.upload(empty, DocumentType.RECEIPT, UUID.randomUUID(), null, "dealer"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("непустой файл");
    }

    @Test
    void upload_WhenFileExceedsFiveMegabytes_ThrowsException() {
        MultipartFile oversized = mock(MultipartFile.class);
        when(oversized.isEmpty()).thenReturn(false);
        when(oversized.getSize()).thenReturn(5L * 1024 * 1024 + 1);
        when(oversized.getContentType()).thenReturn("image/png");

        assertThatThrownBy(() -> service.upload(oversized, DocumentType.RECEIPT, UUID.randomUUID(), null, "dealer"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("5 МБ");
    }

    @Test
    void upload_WhenProductAndClaimAreSpecified_ThrowsException() {
        UUID productId = UUID.randomUUID();
        UUID claimId = UUID.randomUUID();

        assertThatThrownBy(() -> service.upload(validFile, DocumentType.RECEIPT, productId, claimId, "dealer"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ровно с одним");
    }

    @Test
    void upload_WhenOwnerIsMissing_ThrowsException() {
        assertThatThrownBy(() -> service.upload(validFile, DocumentType.RECEIPT, null, null, "dealer"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ровно с одним");
    }

    @Test
    void upload_WhenProductDocumentIsNotReceipt_ThrowsException() {
        assertThatThrownBy(() -> service.upload(validFile, DocumentType.DEFECT_PHOTO, UUID.randomUUID(), null, "client"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("только чек");
    }

    @Test
    void receiptMustBelongToProduct() {
        assertThatThrownBy(() -> service.upload(validFile, DocumentType.RECEIPT, null, UUID.randomUUID(), "client"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("к товару");
        verify(repository, never()).save(any());
    }

    @Test
    void upload_WhenClaimDocumentIsValid_StoresDocumentWithoutVerifyingProduct() throws Exception {
        UUID claimId = UUID.randomUUID();
        when(claimsClient.getClaim(claimId)).thenReturn(new Claim());
        when(storage.store(any(InputStream.class), eq(".pdf"))).thenReturn("stored-act.pdf");

        Document result = service.upload(validFile, DocumentType.ACT, null, claimId, "engineer");

        assertThat(result.getClaimId()).isEqualTo(claimId);
        assertThat(result.getType()).isEqualTo(DocumentType.ACT);
        assertThat(result.getStoredName()).isEqualTo("stored-act.pdf");
        verify(repository).save(any(DocumentEntity.class));
        verify(warrantyClient, never()).verify(any());
    }
}
