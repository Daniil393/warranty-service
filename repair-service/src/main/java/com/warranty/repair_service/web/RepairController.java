package com.warranty.repair_service.web;

import com.warranty.repair_service.service.PartOrderService;
import com.warranty.repair_service.service.RepairService;
import com.warranty.contracts.domain.PartOrder;
import com.warranty.contracts.domain.PartStatus;
import com.warranty.contracts.domain.RepairCase;
import com.warranty.contracts.domain.RepairResult;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
public class RepairController {
    private final RepairService repairService;
    private final PartOrderService partOrderService;

    public RepairController(RepairService repairService, PartOrderService partOrderService) {
        this.repairService = repairService;
        this.partOrderService = partOrderService;
    }

    @GetMapping("/repair-cases")
    public List<RepairCase> list(@RequestParam(required = false) UUID engineerId) { return repairService.list(engineerId); }
    @GetMapping("/repair-cases/{id}")
    public RepairCase get(@PathVariable UUID id) { return repairService.get(id); }
    @GetMapping("/repair-cases/claim/{claimId}")
    public RepairCase getByClaim(@PathVariable UUID claimId) { return repairService.getByClaim(claimId); }
    @PostMapping("/repair-cases")
    public RepairCase create(@RequestBody CreateRepairRequest request) { return repairService.create(request.claimId(), request.engineerId()); }
    @PostMapping("/repair-cases/{id}/assign")
    public RepairCase assign(@PathVariable UUID id, @RequestBody AssignRequest request) { return repairService.assign(id, request.engineerId()); }
    @PostMapping("/repair-cases/{id}/diagnosis")
    public RepairCase diagnosis(@PathVariable UUID id, @RequestBody DiagnosisRequest request) { return repairService.saveDiagnosis(id, request.diagnosis()); }
    @PostMapping("/repair-cases/{id}/complete")
    public RepairCase complete(@PathVariable UUID id, @RequestBody CompleteRepairRequest request) {
        return repairService.complete(id, request.workPerformed(), request.result(), request.cost());
    }
    @DeleteMapping("/repair-cases/{id}")
    public void delete(@PathVariable UUID id) { repairService.delete(id); }

    @GetMapping("/part-orders/repair/{repairId}")
    public List<PartOrder> parts(@PathVariable UUID repairId) { return partOrderService.forRepair(repairId); }
    @GetMapping("/part-orders/{id}")
    public PartOrder part(@PathVariable UUID id) { return partOrderService.get(id); }
    @PostMapping("/part-orders")
    public PartOrder createPart(@RequestBody PartRequest request) {
        return partOrderService.create(request.repairId(), request.partName(), request.supplier(), request.expectedDate(), request.cost());
    }
    @PutMapping("/part-orders/{id}")
    public PartOrder updatePart(@PathVariable UUID id, @RequestBody PartRequest request) {
        return partOrderService.update(id, request.partName(), request.supplier(), request.expectedDate(), request.cost());
    }
    @PostMapping("/part-orders/{id}/status")
    public PartOrder changePartStatus(@PathVariable UUID id, @RequestBody PartStatusRequest request) {
        return partOrderService.changeStatus(id, request.status());
    }
    @DeleteMapping("/part-orders/{id}")
    public void deletePart(@PathVariable UUID id) { partOrderService.delete(id); }

    public record CreateRepairRequest(UUID claimId, UUID engineerId) { }
    public record AssignRequest(UUID engineerId) { }
    public record DiagnosisRequest(String diagnosis) { }
    public record CompleteRepairRequest(String workPerformed, RepairResult result, BigDecimal cost) { }
    public record PartRequest(UUID repairId, String partName, String supplier,
                              @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expectedDate, BigDecimal cost) { }
    public record PartStatusRequest(PartStatus status) { }
}
