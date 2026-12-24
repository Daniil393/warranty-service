package com.warranty.api_gateway.web;

import com.warranty.contracts.domain.Engineer;
import com.warranty.api_gateway.service.EngineerService;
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
@RequestMapping("/engineers")
@PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR', 'MANAGER')")
public class EngineerController {
    private final EngineerService engineerService;

    public EngineerController(EngineerService engineerService) {
        this.engineerService = engineerService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("engineers", engineerService.list());
        return "engineers/list";
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('ADMIN')")
    public String createForm(Model model) {
        model.addAttribute("engineer", new Engineer());
        return "engineers/form";
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public String create(@Valid @ModelAttribute Engineer engineer, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "engineers/form";
        }
        engineerService.create(engineer);
        return "redirect:/engineers";
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasRole('ADMIN')")
    public String editForm(@PathVariable UUID id, Model model) {
        model.addAttribute("engineer", engineerService.get(id));
        return "engineers/form";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String update(@PathVariable UUID id, @Valid @ModelAttribute Engineer engineer, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "engineers/form";
        }
        engineerService.update(id, engineer);
        return "redirect:/engineers";
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public String delete(@PathVariable UUID id) {
        engineerService.delete(id);
        return "redirect:/engineers";
    }
}
