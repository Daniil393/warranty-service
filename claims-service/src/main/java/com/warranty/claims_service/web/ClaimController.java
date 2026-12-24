package com.warranty.claims_service.web;

import com.warranty.claims_service.service.ClaimService;
import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.ClaimStatusLog;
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
@RequestMapping("/claims")
public class ClaimController {
    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @GetMapping
    public List<Claim> list(@RequestParam(required = false) ClaimStatus status,
                            @RequestParam(required = false) String query,
                            @RequestParam(required = false) UUID customerId,
                            @RequestParam(required = false) UUID engineerId) {
        return claimService.list(status, query, customerId, engineerId);
    }

    @GetMapping("/{id}/summary")
    public Claim summary(@PathVariable UUID id) { return claimService.summary(id); }

    @GetMapping("/{id}")
    public Claim get(@PathVariable UUID id) { return claimService.get(id); }

    @PostMapping
    public Claim create(@RequestBody CreateClaimRequest request) {
        return claimService.create(request.productId(), request.issueType(), request.description(), request.actor());
    }

    @PutMapping("/{id}")
    public Claim update(@PathVariable UUID id, @RequestBody UpdateClaimRequest request) {
        return claimService.update(id, request.issueType(), request.description());
    }

    @PostMapping("/{id}/dispatch")
    public Claim dispatch(@PathVariable UUID id, @RequestParam UUID engineerId,
                          @org.springframework.web.bind.annotation.RequestHeader("X-User") String actor) {
        return claimService.dispatch(id, engineerId, actor);
    }

    @PostMapping("/{id}/status")
    public Claim changeStatus(@PathVariable UUID id, @RequestBody ChangeStatusRequest request,
                              @org.springframework.web.bind.annotation.RequestHeader("X-User-Role") String role) {
        return claimService.changeStatus(id, request.status(), request.actor(), request.comment(), "CUSTOMER".equals(role));
    }

    @GetMapping("/{id}/history")
    public List<ClaimStatusLog> history(@PathVariable UUID id) { return claimService.history(id); }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id) { claimService.delete(id); }

    @GetMapping("/internal/exists")
    public boolean existsForProduct(@RequestParam UUID productId) { return claimService.existsForProduct(productId); }

    public record CreateClaimRequest(UUID productId, String issueType, String description, String actor) { }
    public record UpdateClaimRequest(String issueType, String description) { }
    public record ChangeStatusRequest(ClaimStatus status, String actor, String comment) { }
}
