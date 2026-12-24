package com.warranty.repair_service.web;

import com.warranty.repair_service.service.DocumentClient;
import com.warranty.repair_service.service.RepairService;
import com.warranty.contracts.domain.Document;
import com.warranty.contracts.domain.RepairCase;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
public class RepairDocumentController {
    private final RepairService repairService;
    private final DocumentClient documentClient;

    public RepairDocumentController(RepairService repairService, DocumentClient documentClient) {
        this.repairService = repairService;
        this.documentClient = documentClient;
    }

    @PostMapping("/repair-cases/{id}/documents")
    public Document uploadAct(@PathVariable UUID id, @RequestParam MultipartFile file, @RequestParam String actor) {
        RepairCase repair = repairService.get(id);
        return documentClient.uploadAct(file, repair.getClaimId(), actor);
    }
}
