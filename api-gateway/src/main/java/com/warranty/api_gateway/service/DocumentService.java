package com.warranty.api_gateway.service;
import com.warranty.contracts.service.BusinessException;

import com.warranty.support.service.RestClients;

import com.warranty.contracts.domain.Document;
import com.warranty.contracts.domain.DocumentType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Service
public class DocumentService {
    private final RestClient client;
    private final ProductService productService;
    private final ClaimService claimService;

    public DocumentService(@Value("${services.documents.url}") String baseUrl,
                           ProductService productService, ClaimService claimService) {
        this.client = RestClients.create(baseUrl);
        this.productService = productService;
        this.claimService = claimService;
    }

    public Document upload(MultipartFile file, DocumentType type, UUID productId, UUID claimId, String actor) {
        try {
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            org.springframework.http.HttpHeaders fileHeaders = new org.springframework.http.HttpHeaders();
            fileHeaders.setContentType(file.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM
                    : MediaType.parseMediaType(file.getContentType()));
            body.add("file", new org.springframework.http.HttpEntity<>(new NamedFile(file), fileHeaders));
            body.add("type", type.name());
            if (productId != null) body.add("productId", productId.toString());
            if (claimId != null) body.add("claimId", claimId.toString());
            body.add("actor", actor);
            Document document = client.post().uri("/documents").contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body).retrieve().body(Document.class);
            return enrich(document);
        } catch (IOException exception) {
            throw new BusinessException("Не удалось прочитать файл", exception);
        }
    }

    public Document get(UUID id) {
        return enrich(client.get().uri("/documents/{id}", id).retrieve().body(Document.class));
    }

    public Resource load(Document document) {
        return client.get().uri("/documents/{id}/download", document.getId()).retrieve().body(Resource.class);
    }

    public List<Document> search(List<UUID> products, List<UUID> claims) {
        return client.post().uri("/documents/search").body(java.util.Map.of("products",products,"claims",claims))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Document> forClaim(UUID claimId) {
        List<Document> documents = client.get().uri("/documents?claimId={claimId}", claimId).retrieve()
                .body(new ParameterizedTypeReference<>() {});
        return documents == null ? List.of() : documents.stream().map(this::enrich).toList();
    }

    public List<Document> forProduct(UUID productId) {
        List<Document> documents = client.get().uri("/documents?productId={productId}", productId).retrieve()
                .body(new ParameterizedTypeReference<>() {});
        return documents == null ? List.of() : documents.stream().map(this::enrich).toList();
    }

    public void delete(UUID id) {
        client.delete().uri("/documents/{id}", id).retrieve().toBodilessEntity();
    }

    private Document enrich(Document document) {
        if (document != null && document.getProductId() != null) {
            document.setProduct(productService.get(document.getProductId()));
        } else if (document != null && document.getClaimId() != null) {
            document.setClaim(claimService.get(document.getClaimId()));
        }
        return document;
    }

    private static final class NamedFile extends ByteArrayResource {
        private final String filename;

        private NamedFile(MultipartFile file) throws IOException {
            super(file.getBytes());
            this.filename = file.getOriginalFilename() == null ? "document" : file.getOriginalFilename();
        }

        @Override
        public String getFilename() {
            return filename;
        }

        @Override
        public String getDescription() {
            return filename;
        }
    }
}
