package com.warranty.api_gateway.web;

import com.warranty.contracts.domain.Document;
import com.warranty.contracts.domain.DocumentType;
import com.warranty.api_gateway.service.AccessService;
import com.warranty.contracts.service.BusinessException;
import com.warranty.api_gateway.service.ClaimService;
import com.warranty.api_gateway.service.DocumentService;
import com.warranty.api_gateway.service.ProductService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Controller
@RequestMapping("/documents")
public class DocumentController {
    private final DocumentService documentService;
    private final ProductService productService;
    private final ClaimService claimService;
    private final AccessService accessService;

    public DocumentController(DocumentService documentService, ProductService productService,
                              ClaimService claimService, AccessService accessService) {
        this.documentService = documentService;
        this.productService = productService;
        this.claimService = claimService;
        this.accessService = accessService;
    }

    @GetMapping
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('CUSTOMER','ADMIN','OPERATOR','MANAGER')")
    public String list(Authentication authentication, org.springframework.ui.Model model) {
        var account = accessService.account(authentication);
        var id = account.getCustomerId();
        var products = id == null ? productService.list(null) : productService.listForCustomer(id);
        var claims = claimService.list(null,null,id,null);
        model.addAttribute("docs", documentService.search(products.stream().map(p -> p.getId()).toList(),
                claims.stream().map(c -> c.getId()).toList()));
        return "documents";
    }

    @PostMapping("/upload")
    public String upload(@RequestParam MultipartFile file, @RequestParam DocumentType type,
                         @RequestParam(required = false) UUID productId,
                         @RequestParam(required = false) UUID claimId,
                         Authentication authentication) {
        var role = accessService.account(authentication).getRole();
        if (productId != null) {
            if (role != com.warranty.contracts.domain.Role.DEALER || type != DocumentType.RECEIPT)
                throw new org.springframework.security.access.AccessDeniedException("Чек добавляет дилер");
            accessService.requireManageProduct(authentication, productService.get(productId));
        } else if (claimId != null) {
            var claim = claimService.get(claimId);
            accessService.requireViewClaim(authentication, claim);
            boolean allowed = switch (role) {
                case ENGINEER, OPERATOR -> type == DocumentType.ACT
                        && claim.getStatus() == com.warranty.contracts.domain.ClaimStatus.READY;
                case CUSTOMER -> (type == DocumentType.SERIAL_PHOTO || type == DocumentType.DEFECT_PHOTO)
                        && claim.getStatus().canCustomerCancel();
                default -> false;
            };
            if (!allowed) throw new org.springframework.security.access.AccessDeniedException("Нельзя добавить этот документ");
        } else {
            throw new BusinessException("Не указан объект документа");
        }
        Document document = documentService.upload(file, type, productId, claimId, authentication.getName());
        return document.getProduct() != null ? "redirect:/products/" + document.getProduct().getId()
                : "redirect:/claims/" + document.getClaim().getId();
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable UUID id, Authentication authentication) {
        Document document = documentService.get(id);
        if (document.getProduct() != null) {
            accessService.requireViewProduct(authentication, document.getProduct());
        } else {
            accessService.requireViewClaim(authentication, document.getClaim());
        }
        Resource resource = documentService.load(document);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(document.getOriginalFileName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.getMimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentLength(document.getFileSize())
                .body(resource);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable UUID id, Authentication authentication) {
        Document document = documentService.get(id);
        if (!authentication.getName().equals(document.getUploadedBy()))
            throw new org.springframework.security.access.AccessDeniedException("Удалить можно только свой документ");
        String redirect;
        if (document.getProduct() != null) {
            if (accessService.account(authentication).getRole() != com.warranty.contracts.domain.Role.DEALER)
                throw new org.springframework.security.access.AccessDeniedException("Чеком управляет дилер");
            accessService.requireManageProduct(authentication, document.getProduct());
            redirect = "redirect:/products/" + document.getProduct().getId();
        } else {
            accessService.requireViewClaim(authentication, document.getClaim());
            if (document.getClaim().getStatus().isFinal() || document.getType() == DocumentType.ACT
                    || !document.getClaim().getStatus().canCustomerCancel())
                throw new org.springframework.security.access.AccessDeniedException("Документ уже принят в работу");
            redirect = "redirect:/claims/" + document.getClaim().getId();
        }
        documentService.delete(id);
        return redirect;
    }
}
