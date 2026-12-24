package com.warranty.api_gateway.web;

import com.warranty.contracts.domain.WarrantyRule;
import com.warranty.api_gateway.service.WarrantyRuleService;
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

import java.util.UUID;

@Controller
@RequestMapping("/rules")
@PreAuthorize("hasRole('ADMIN')")
public class WarrantyRuleController {
    private final WarrantyRuleService ruleService;

    public WarrantyRuleController(WarrantyRuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("rules", ruleService.list());
        return "rules/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("rule", new WarrantyRule());
        return "rules/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute WarrantyRule rule, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "rules/form";
        }
        return "redirect:/rules?saved=" + ruleService.create(rule).getId();
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable UUID id, Model model) {
        model.addAttribute("rule", ruleService.get(id));
        return "rules/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable UUID id, @Valid @ModelAttribute WarrantyRule rule, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "rules/form";
        }
        ruleService.update(id, rule);
        return "redirect:/rules";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable UUID id) {
        ruleService.delete(id);
        return "redirect:/rules";
    }
}
