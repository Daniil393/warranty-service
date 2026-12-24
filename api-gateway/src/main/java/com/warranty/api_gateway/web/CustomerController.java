package com.warranty.api_gateway.web;

import com.warranty.contracts.domain.Customer;
import com.warranty.api_gateway.service.ClaimService;
import com.warranty.api_gateway.service.CustomerService;
import com.warranty.api_gateway.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@Controller
@RequestMapping("/customers")
@PreAuthorize("hasAnyRole('ADMIN', 'DEALER', 'OPERATOR', 'MANAGER')")
public class CustomerController {
    private final CustomerService customerService;
    private final ProductService productService;
    private final ClaimService claimService;

    public CustomerController(CustomerService customerService, ProductService productService, ClaimService claimService) {
        this.customerService = customerService;
        this.productService = productService;
        this.claimService = claimService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String query, Model model) {
        model.addAttribute("customers", customerService.list(query));
        model.addAttribute("query", query);
        return "customers/list";
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'DEALER', 'OPERATOR')")
    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("customer", new Customer());
        return "customers/form";
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'DEALER', 'OPERATOR')")
    @PostMapping
    public String create(@Valid @ModelAttribute Customer customer, BindingResult bindingResult) {
        customer.setId(null);
        if (bindingResult.hasErrors()) {
            return "customers/form";
        }
        return "redirect:/customers/" + customerService.create(customer).getId();
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable UUID id, Model model, org.springframework.security.core.Authentication auth) {
        model.addAttribute("customer", customerService.get(id));
        model.addAttribute("products", productService.listForCustomer(id));
        model.addAttribute("claims", auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_DEALER"))
                ? java.util.List.of() : claimService.list(null, null, id, null));
        return "customers/detail";
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'DEALER', 'OPERATOR')")
    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable UUID id, Model model) {
        model.addAttribute("customer", customerService.get(id));
        return "customers/form";
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'DEALER', 'OPERATOR')")
    @PostMapping("/{id}")
    public String update(@PathVariable UUID id, @Valid @ModelAttribute Customer customer, BindingResult bindingResult) {
        customer.setId(id);
        if (bindingResult.hasErrors()) {
            return "customers/form";
        }
        customerService.update(id, customer);
        return "redirect:/customers/" + id;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'DEALER', 'OPERATOR')")
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable UUID id) {
        customerService.delete(id);
        return "redirect:/customers";
    }
}
