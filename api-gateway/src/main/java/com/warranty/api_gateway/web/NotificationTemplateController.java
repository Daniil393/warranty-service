package com.warranty.api_gateway.web;

import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.NotificationChannel;
import com.warranty.contracts.domain.NotificationTemplate;
import com.warranty.api_gateway.service.NotificationTemplateService;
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
@RequestMapping("/notification-templates")
@PreAuthorize("hasRole('ADMIN')")
public class NotificationTemplateController {
    private final NotificationTemplateService templateService;

    public NotificationTemplateController(NotificationTemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("templates", templateService.list());
        return "notification-templates/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("template", new NotificationTemplate());
        prepare(model);
        return "notification-templates/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute NotificationTemplate template, BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            prepare(model);
            return "notification-templates/form";
        }
        templateService.create(template);
        return "redirect:/notification-templates";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable UUID id, Model model) {
        model.addAttribute("template", templateService.get(id));
        prepare(model);
        return "notification-templates/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable UUID id, @Valid @ModelAttribute NotificationTemplate template,
                         BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            prepare(model);
            return "notification-templates/form";
        }
        templateService.update(id, template);
        return "redirect:/notification-templates";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable UUID id) {
        templateService.delete(id);
        return "redirect:/notification-templates";
    }

    private void prepare(Model model) {
        model.addAttribute("statuses", ClaimStatus.values());
        model.addAttribute("channels", NotificationChannel.values());
    }
}
