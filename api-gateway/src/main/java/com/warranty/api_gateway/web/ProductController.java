package com.warranty.api_gateway.web;

import com.warranty.contracts.domain.Product;
import com.warranty.contracts.domain.Role;
import com.warranty.contracts.domain.UserAccount;
import com.warranty.api_gateway.service.AccessService;
import com.warranty.api_gateway.service.ClaimService;
import com.warranty.api_gateway.service.CustomerService;
import com.warranty.api_gateway.service.DocumentService;
import com.warranty.api_gateway.service.ProductRegistrationService;
import com.warranty.api_gateway.service.ProductService;
import com.warranty.api_gateway.service.UserService;
import com.warranty.api_gateway.service.WarrantyRuleService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/products")
public class ProductController {
    private final ProductService productService;
    private final ProductRegistrationService registrationService;
    private final CustomerService customerService;
    private final WarrantyRuleService ruleService;
    private final ClaimService claimService;
    private final DocumentService documentService;
    private final AccessService accessService;
    private final UserService userService;

    public ProductController(ProductService productService, ProductRegistrationService registrationService,
                             CustomerService customerService, WarrantyRuleService ruleService,
                             ClaimService claimService, DocumentService documentService,
                             AccessService accessService, UserService userService) {
        this.productService = productService;
        this.registrationService = registrationService;
        this.customerService = customerService;
        this.ruleService = ruleService;
        this.claimService = claimService;
        this.documentService = documentService;
        this.accessService = accessService;
        this.userService = userService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String query, Authentication authentication, Model model) {
        UserAccount account = accessService.account(authentication);
        model.addAttribute("products", account.getRole() == Role.CUSTOMER
                ? productService.listForCustomer(account.getCustomerId()) : productService.list(query));
        model.addAttribute("query", query);
        return "products/list";
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('DEALER')")
    public String createForm(Authentication authentication, Model model) {
        ProductForm form = new ProductForm();
        form.setWarrantyMonths(12);
        UserAccount account = accessService.account(authentication);
        model.addAttribute("productForm", form);
        prepareForm(model, account);
        return "products/form";
    }

    @PostMapping
    @PreAuthorize("hasRole('DEALER')")
    public String create(@Valid @ModelAttribute ProductForm productForm, BindingResult bindingResult,
                         @RequestParam(required = false) MultipartFile receipt,
                         Authentication authentication, Model model) {
        UserAccount account = accessService.account(authentication);
        if (bindingResult.hasErrors()) {
            prepareForm(model, account);
            return "products/form";
        }
        Product product = registrationService.register(toProduct(productForm), productForm.getCustomerId(),
                productForm.getWarrantyRuleId(), receipt, authentication.getName());
        return "redirect:/products/" + product.getId();
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable UUID id, Authentication authentication, Model model) {
        Product product = productService.get(id);
        accessService.requireViewProduct(authentication, product);
        model.addAttribute("product", product);
        model.addAttribute("assessment", productService.assess(product, java.time.LocalDate.now()));
        var viewer = accessService.account(authentication);
        boolean managesProduct = viewer.getRole() == Role.ADMIN || viewer.getRole() == Role.DEALER;
        model.addAttribute("canDeleteProduct", managesProduct && !claimService.existsForProduct(id));
        model.addAttribute("claims", viewer.getRole() == Role.DEALER ? java.util.List.of() :
                claimService.list(null, null, viewer.getCustomerId(), viewer.getEngineerId()).stream()
                .filter(claim -> claim.getProduct().getId().equals(id)).toList());
        model.addAttribute("documents", documentService.forProduct(id));
        return "products/detail";
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEALER')")
    public String editForm(@PathVariable UUID id, Authentication authentication, Model model) {
        Product product = productService.get(id);
        accessService.requireManageProduct(authentication, product);
        model.addAttribute("productForm", toForm(product));
        model.addAttribute("productId", id);
        prepareForm(model, accessService.account(authentication));
        return "products/form";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEALER')")
    public String update(@PathVariable UUID id, @Valid @ModelAttribute ProductForm productForm,
                         BindingResult bindingResult, Authentication authentication, Model model) {
        Product existing = productService.get(id);
        accessService.requireManageProduct(authentication, existing);
        productForm.setCustomerId(existing.getCustomer().getId());
        if (bindingResult.hasErrors()) {
            model.addAttribute("productId", id);
            prepareForm(model, accessService.account(authentication));
            return "products/form";
        }
        productService.update(id, toProduct(productForm), productForm.getWarrantyRuleId());
        return "redirect:/products/" + id;
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEALER')")
    public String delete(@PathVariable UUID id, Authentication authentication) {
        accessService.requireManageProduct(authentication, productService.get(id));
        productService.delete(id);
        return "redirect:/products";
    }

    private void prepareForm(Model model, UserAccount account) {
        model.addAttribute("rules", ruleService.list());
        model.addAttribute("customers", account.getRole() == Role.CUSTOMER && account.getCustomer() != null
                ? List.of(account.getCustomer()) : customerService.list(null));
    }

    private Product toProduct(ProductForm form) {
        Product product = new Product();
        product.setModel(form.getModel());
        product.setSerialNumber(form.getSerialNumber());
        product.setPurchaseDate(form.getPurchaseDate());
        product.setPurchasePlace(form.getPurchasePlace());
        product.setWarrantyMonths(form.getWarrantyMonths());
        return product;
    }

    private ProductForm toForm(Product product) {
        ProductForm form = new ProductForm();
        form.setCustomerId(product.getCustomer().getId());
        form.setWarrantyRuleId(product.getWarrantyRule() == null ? null : product.getWarrantyRule().getId());
        form.setModel(product.getModel());
        form.setSerialNumber(product.getSerialNumber());
        form.setPurchaseDate(product.getPurchaseDate());
        form.setPurchasePlace(product.getPurchasePlace());
        form.setWarrantyMonths(product.getWarrantyMonths());
        return form;
    }
}
