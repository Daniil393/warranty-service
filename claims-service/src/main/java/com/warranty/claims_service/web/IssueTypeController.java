package com.warranty.claims_service.web;

import com.warranty.claims_service.service.IssueTypeService;
import com.warranty.contracts.domain.IssueType;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/issue-types")
public class IssueTypeController {
    private final IssueTypeService issueTypeService;

    public IssueTypeController(IssueTypeService issueTypeService) {
        this.issueTypeService = issueTypeService;
    }

    @GetMapping
    public List<IssueType> list(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return activeOnly ? issueTypeService.active() : issueTypeService.list();
    }
    @GetMapping("/{id}")
    public IssueType get(@PathVariable UUID id) { return issueTypeService.get(id); }
    @PostMapping
    public IssueType create(@Valid @RequestBody IssueType issueType) { return issueTypeService.create(issueType); }
    @PutMapping("/{id}")
    public IssueType update(@PathVariable UUID id, @Valid @RequestBody IssueType issueType) { return issueTypeService.update(id, issueType); }
    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id) { issueTypeService.delete(id); }
}
