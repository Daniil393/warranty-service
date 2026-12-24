package com.warranty.api_gateway.web;

import com.warranty.contracts.domain.PartStatus;
import com.warranty.contracts.domain.RepairCase;
import com.warranty.contracts.domain.RepairResult;
import com.warranty.contracts.domain.Role;
import com.warranty.contracts.domain.UserAccount;
import com.warranty.api_gateway.service.AccessService;
import com.warranty.api_gateway.service.EngineerService;
import com.warranty.api_gateway.service.PartOrderService;
import com.warranty.api_gateway.service.RepairService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Controller
@RequestMapping("/repairs")
public class RepairController {
    private final RepairService repairService;
    private final PartOrderService partOrderService;
    private final EngineerService engineerService;
    private final AccessService accessService;

    public RepairController(RepairService repairService, PartOrderService partOrderService,
                            EngineerService engineerService, AccessService accessService) {
        this.repairService = repairService;
        this.partOrderService = partOrderService;
        this.engineerService = engineerService;
        this.accessService = accessService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR', 'MANAGER', 'ENGINEER')")
    public String list(@RequestParam(defaultValue = "all") String view, Authentication authentication, Model model) {
        UserAccount account = accessService.account(authentication);
        UUID engineerId = account.getRole() == Role.ENGINEER ? account.getEngineerId() : null;
        model.addAttribute("repairs", repairService.list(engineerId).stream()
                .filter(item -> !"history".equals(view) || item.getFinishedAt() != null).toList());
        model.addAttribute("historyView", "history".equals(view));
        return "repairs/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable UUID id, Authentication authentication, Model model) {
        RepairCase repair = repairService.get(id);
        accessService.requireViewRepair(authentication, repair);
        model.addAttribute("repair", repair);
        model.addAttribute("parts", partOrderService.forRepair(id));
        model.addAttribute("partStatuses", PartStatus.values());
        model.addAttribute("results", RepairResult.values());
        model.addAttribute("engineers", engineerService.list());
        return "repairs/detail";
    }

    @PostMapping("/claim/{claimId}/dispatch")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public String dispatch(@PathVariable UUID claimId, @RequestParam UUID engineerId) {
        engineerService.get(engineerId);
        repairService.dispatch(claimId, engineerId);
        return "redirect:/claims/" + claimId;
    }

    @PostMapping("/claim/{claimId}")
    @PreAuthorize("hasRole('ENGINEER')")
    public String create(@PathVariable UUID claimId, Authentication authentication) {
        UserAccount account = accessService.account(authentication);
        RepairCase repair = repairService.create(claimId, account.getEngineerId());
        return "redirect:/repairs/" + repair.getId();
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public String assign(@PathVariable UUID id, @RequestParam UUID engineerId) {
        repairService.assign(id, engineerId);
        return "redirect:/repairs/" + id;
    }

    @PostMapping("/{id}/diagnosis")
    @PreAuthorize("hasRole('ENGINEER')")
    public String diagnosis(@PathVariable UUID id, @RequestParam String diagnosis, Authentication authentication) {
        RepairCase repair = repairService.get(id);
        accessService.requireEngineer(authentication, repair);
        repairService.saveDiagnosis(id, diagnosis);
        return "redirect:/repairs/" + id;
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('ENGINEER')")
    public String complete(@PathVariable UUID id, @RequestParam(required = false) String workPerformed,
                           @RequestParam RepairResult result, @RequestParam(required = false) BigDecimal cost,
                           Authentication authentication) {
        RepairCase repair = repairService.get(id);
        accessService.requireEngineer(authentication, repair);
        repairService.complete(id, workPerformed, result, cost);
        return "redirect:/repairs/" + id;
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasRole('ENGINEER')")
    public String delete(@PathVariable UUID id, Authentication authentication) {
        RepairCase repair = repairService.get(id);
        accessService.requireEngineer(authentication, repair);
        UUID claimId = repair.getClaim().getId();
        repairService.delete(id);
        return "redirect:/claims/" + claimId;
    }

    @PostMapping("/{id}/parts")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENGINEER')")
    public String addPart(@PathVariable UUID id, @RequestParam String partName, @RequestParam String supplier,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expectedDate,
                          @RequestParam(required = false) BigDecimal cost, Authentication authentication) {
        accessService.requireModifyRepair(authentication, repairService.get(id));
        partOrderService.create(id, partName, supplier, expectedDate, cost);
        return "redirect:/repairs/" + id;
    }

    @PostMapping("/parts/{partId}/update")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENGINEER')")
    public String updatePart(@PathVariable UUID partId, @RequestParam String partName, @RequestParam String supplier,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expectedDate,
                             @RequestParam(required = false) BigDecimal cost, Authentication authentication) {
        var order = partOrderService.get(partId);
        accessService.requireModifyRepair(authentication, order.getRepairCase());
        partOrderService.update(partId, partName, supplier, expectedDate, cost);
        return "redirect:/repairs/" + order.getRepairCase().getId();
    }

    @PostMapping("/parts/{partId}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENGINEER')")
    public String partStatus(@PathVariable UUID partId, @RequestParam PartStatus status, Authentication authentication) {
        var order = partOrderService.get(partId);
        accessService.requireModifyRepair(authentication, order.getRepairCase());
        partOrderService.changeStatus(partId, status);
        return "redirect:/repairs/" + order.getRepairCase().getId();
    }

    @PostMapping("/parts/{partId}/delete")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENGINEER')")
    public String deletePart(@PathVariable UUID partId, Authentication authentication) {
        var order = partOrderService.get(partId);
        accessService.requireModifyRepair(authentication, order.getRepairCase());
        UUID repairId = order.getRepairCase().getId();
        partOrderService.delete(partId);
        return "redirect:/repairs/" + repairId;
    }
}
