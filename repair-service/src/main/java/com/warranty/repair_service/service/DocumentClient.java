package com.warranty.repair_service.service;

import com.warranty.contracts.domain.Document;
import com.warranty.contracts.domain.DocumentType;
import com.warranty.contracts.service.BusinessException;
import com.warranty.support.service.RestClients;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@Component
public class DocumentClient {
    private final RestClient client;

    public DocumentClient(@Value("${services.documents.url}") String baseUrl) {
        this.client = RestClients.create(baseUrl);
    }

    public Document uploadAct(MultipartFile file, UUID claimId, String actor) {
        try {
            HttpHeaders fileHeaders = new HttpHeaders();
            fileHeaders.setContentType(file.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM
                    : MediaType.parseMediaType(file.getContentType()));
            ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename() == null ? "act" : file.getOriginalFilename();
                }
            };
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new HttpEntity<>(resource, fileHeaders));
            body.add("type", DocumentType.ACT.name());
            body.add("claimId", claimId.toString());
            body.add("actor", actor);
            return client.post().uri("/documents").contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body).retrieve().body(Document.class);
        } catch (IOException exception) {
            throw new BusinessException("Не удалось прочитать акт выполненных работ", exception);
        }
    }
}
