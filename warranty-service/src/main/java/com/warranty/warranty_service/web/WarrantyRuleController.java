package com.warranty.warranty_service.web;

import com.warranty.contracts.domain.WarrantyRule;
import com.warranty.warranty_service.service.WarrantyRuleService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/rules")
public class WarrantyRuleController {
    private final WarrantyRuleService ruleService;

    public WarrantyRuleController(WarrantyRuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping
    public List<WarrantyRule> list() { return ruleService.list(); }
    @GetMapping("/{id}")
    public WarrantyRule get(@PathVariable UUID id) { return ruleService.get(id); }
    @PostMapping
    public WarrantyRule create(@Valid @RequestBody WarrantyRule rule) { return ruleService.create(rule); }
    @PutMapping("/{id}")
    public WarrantyRule update(@PathVariable UUID id, @Valid @RequestBody WarrantyRule rule) { return ruleService.update(id, rule); }
    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id) { ruleService.delete(id); }
}
