package com.warranty.api_gateway.web;

import com.warranty.contracts.domain.IssueType;
import com.warranty.api_gateway.service.IssueTypeService;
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
@RequestMapping("/issue-types")
@PreAuthorize("hasRole('ADMIN')")
public class IssueTypeController {
    private final IssueTypeService issueTypeService;

    public IssueTypeController(IssueTypeService issueTypeService) {
        this.issueTypeService = issueTypeService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("issueTypes", issueTypeService.list());
        return "issue-types/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("issueType", new IssueType());
        return "issue-types/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute IssueType issueType, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "issue-types/form";
        }
        issueTypeService.create(issueType);
        return "redirect:/issue-types";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable UUID id, Model model) {
        model.addAttribute("issueType", issueTypeService.get(id));
        return "issue-types/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable UUID id, @Valid @ModelAttribute IssueType issueType, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "issue-types/form";
        }
        issueTypeService.update(id, issueType);
        return "redirect:/issue-types";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable UUID id) {
        issueTypeService.delete(id);
        return "redirect:/issue-types";
    }
}
