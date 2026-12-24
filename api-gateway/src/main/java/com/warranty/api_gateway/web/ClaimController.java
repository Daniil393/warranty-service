package com.warranty.api_gateway.web;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.Role;
import com.warranty.contracts.domain.UserAccount;
import com.warranty.api_gateway.service.AccessService;
import com.warranty.contracts.service.BusinessException;
import com.warranty.api_gateway.service.ClaimService;
import com.warranty.api_gateway.patterns.structural.ClaimWorkflowFacade;
import com.warranty.api_gateway.service.DocumentService;
import com.warranty.api_gateway.service.EngineerService;
import com.warranty.api_gateway.service.IssueTypeService;
import com.warranty.api_gateway.service.NotificationService;
import com.warranty.api_gateway.service.ProductService;
import com.warranty.api_gateway.service.RepairService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.warranty.api_gateway.service.ClaimQueue;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/claims")
public class ClaimController {
    private final ClaimQueue queue;
    private final ClaimService claimService;
    private final ClaimWorkflowFacade workflowService;
    private final ProductService productService;
    private final IssueTypeService issueTypeService;
    private final EngineerService engineerService;
    private final RepairService repairService;
    private final DocumentService documentService;
    private final NotificationService notificationService;
    private final AccessService accessService;

    public ClaimController(ClaimQueue queue, ClaimService claimService, ClaimWorkflowFacade workflowService,
                           ProductService productService, IssueTypeService issueTypeService,
                           EngineerService engineerService, RepairService repairService,
                           DocumentService documentService, NotificationService notificationService,
                           AccessService accessService) {
        this.queue = queue;
        this.claimService = claimService;
        this.workflowService = workflowService;
        this.productService = productService;
        this.issueTypeService = issueTypeService;
        this.engineerService = engineerService;
        this.repairService = repairService;
        this.documentService = documentService;
        this.notificationService = notificationService;
        this.accessService = accessService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) ClaimStatus status,
                       @RequestParam(required = false) String query, @RequestParam(defaultValue = "all") String view,
                       @RequestParam(required = false) LocalDate day,
                       @RequestParam(defaultValue = "false") boolean completed,
                       Authentication authentication, Model model) {
        UserAccount account = accessService.account(authentication);
        if (account.getRole() == Role.DEALER) {
            throw new AccessDeniedException("Дилеру недоступна очередь заявок");
        }
        UUID customerId = account.getRole() == Role.CUSTOMER ? account.getCustomerId() : null;
        UUID engineerId = account.getRole() == Role.ENGINEER ? account.getEngineerId() : null;
        var items = claimService.list(status, query, customerId, engineerId);
        var snapshot = queue.load(account, items);
        model.addAttribute("queue", snapshot);
        model.addAttribute("scope", view);
        var periodItems = items.stream()
                .filter(c -> day == null || ClaimQueue.matchesDay(c, day, completed)).toList();
        var counts = new LinkedHashMap<String, Long>();
        for (String key : List.of("all", "active", "today", "late", "waiting", "ready")) {
            counts.put(key, periodItems.stream().filter(c -> snapshot.matches(c, key)).count());
        }
        model.addAttribute("counts", counts);
        model.addAttribute("day", day);
        model.addAttribute("completed", completed);
        model.addAttribute("claims", periodItems.stream().filter(c -> snapshot.matches(c,view)).toList());
        model.addAttribute("statuses", ClaimStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("query", query);
        return "claims/list";
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('CUSTOMER')")
    public String createForm(@RequestParam(required = false) UUID productId, Authentication authentication, Model model) {
        UserAccount account = accessService.account(authentication);
        model.addAttribute("products", productService.listForCustomer(account.getCustomerId()));
        model.addAttribute("issueTypes", issueTypeService.active());
        model.addAttribute("selectedProductId", productId);
        if (productId != null) {
            accessService.requireViewProduct(authentication, productService.get(productId));
        }
        return "claims/form";
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public String create(@RequestParam UUID productId, @RequestParam String issueType,
                         @RequestParam(required = false) String description,
                         @RequestParam(required = false) org.springframework.web.multipart.MultipartFile serialPhoto,
                         @RequestParam(required = false) org.springframework.web.multipart.MultipartFile defectPhoto,
                         org.springframework.web.servlet.mvc.support.RedirectAttributes flash, Authentication authentication) {
        if (issueType.isBlank() || issueType.length()>100 || description!=null && description.length()>2000)
            throw new BusinessException("Проверьте тип неисправности и описание");
        accessService.requireViewProduct(authentication, productService.get(productId));
        Claim claim = claimService.create(productId, issueType, description, authentication.getName());
        flash.addFlashAttribute("notice","Заявка создана");
        try {
        if (serialPhoto != null && !serialPhoto.isEmpty()) {
            documentService.upload(serialPhoto, com.warranty.contracts.domain.DocumentType.SERIAL_PHOTO,
                    null, claim.getId(), authentication.getName());
        }
        if (defectPhoto != null && !defectPhoto.isEmpty()) {
            documentService.upload(defectPhoto, com.warranty.contracts.domain.DocumentType.DEFECT_PHOTO,
                    null, claim.getId(), authentication.getName());
        }
        } catch (org.springframework.web.client.RestClientException | BusinessException error) {
            flash.addFlashAttribute("uploadError","Заявка создана. Проверьте вложения и добавьте недостающие файлы ниже.");
        }
        return "redirect:/claims/" + claim.getId();
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable UUID id, Authentication authentication, Model model) {
        Claim claim = claimService.get(id);
        accessService.requireViewClaim(authentication, claim);
        model.addAttribute("claim", claim);
        model.addAttribute("history", claimService.history(id));
        var documents = new java.util.ArrayList<>(documentService.forClaim(id));
        documents.addAll(documentService.forProduct(claim.getProductId()));
        model.addAttribute("documents", documents);
        var stages = java.util.List.of(ClaimStatus.NEW,ClaimStatus.CHECKING,ClaimStatus.DIAGNOSTICS,ClaimStatus.REPAIR,
                ClaimStatus.TESTING,ClaimStatus.READY,ClaimStatus.CLOSED);
        if (!stages.contains(claim.getStatus())) {
            stages = java.util.List.of(ClaimStatus.NEW,claim.getStatus());
        }
        model.addAttribute("steps",stages);
        model.addAttribute("currentStep",stages.indexOf(claim.getStatus()));
        model.addAttribute("notifications", notificationService.forClaim(id));
        model.addAttribute("repair", repairService.getByClaim(id));
        model.addAttribute("engineers", engineerService.list());
        var account = accessService.account(authentication);
        model.addAttribute("allowedTransitions", claim.getAllowedTransitions().stream()
                .filter(target -> accessService.canChange(account, claim, target)).toList());
        return "claims/detail";
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasRole('CUSTOMER')")
    public String editForm(@PathVariable UUID id, Authentication authentication, Model model) {
        Claim claim = claimService.get(id);
        accessService.requireViewClaim(authentication, claim);
        model.addAttribute("claim", claim);
        model.addAttribute("issueTypes", issueTypeService.active());
        return "claims/edit";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public String update(@PathVariable UUID id, @RequestParam String issueType,
                         @RequestParam(required = false) String description, Authentication authentication) {
        accessService.requireViewClaim(authentication, claimService.get(id));
        claimService.update(id, issueType, description);
        return "redirect:/claims/" + id;
    }

    @PostMapping("/{id}/status")
    public String changeStatus(@PathVariable UUID id, @RequestParam ClaimStatus status,
                               @RequestParam(required = false) String comment,
                               Authentication authentication) {
        workflowService.changeStatus(id, status, authentication, comment);
        return "redirect:/claims/" + id;
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public String delete(@PathVariable UUID id) {
        claimService.delete(id);
        return "redirect:/claims";
    }
}
