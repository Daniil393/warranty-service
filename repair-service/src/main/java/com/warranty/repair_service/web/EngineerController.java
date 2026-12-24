package com.warranty.repair_service.web;

import com.warranty.repair_service.service.EngineerService;
import com.warranty.contracts.domain.Engineer;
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
@RequestMapping("/engineers")
public class EngineerController {
    private final EngineerService engineerService;

    public EngineerController(EngineerService engineerService) {
        this.engineerService = engineerService;
    }

    @GetMapping
    public List<Engineer> list() { return engineerService.list(); }
    @GetMapping("/{id}")
    public Engineer get(@PathVariable UUID id) { return engineerService.get(id); }
    @PostMapping
    public Engineer create(@Valid @RequestBody Engineer engineer) { return engineerService.create(engineer); }
    @PutMapping("/{id}")
    public Engineer update(@PathVariable UUID id, @Valid @RequestBody Engineer engineer) { return engineerService.update(id, engineer); }
    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id) { engineerService.delete(id); }
}
