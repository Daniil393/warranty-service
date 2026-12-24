package com.warranty.api_gateway.web;

import com.warranty.api_gateway.service.ClaimService;
import com.warranty.contracts.service.NotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.HttpClientErrorException;

import java.util.UUID;

@Controller
@RequestMapping("/track")
public class TrackController {
    private final ClaimService claimService;

    public TrackController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @GetMapping
    public String track(@RequestParam(required = false) String claimId, Model model) {
        if (claimId == null || claimId.isBlank()) {
            return "track";
        }
        try {
            UUID id = UUID.fromString(claimId.trim());
            if (!id.toString().equalsIgnoreCase(claimId.trim())) throw new IllegalArgumentException();
            model.addAttribute("claim", claimService.get(id));
        } catch (IllegalArgumentException | NotFoundException | HttpClientErrorException.NotFound exception) {
            model.addAttribute("error", "Заявка с таким номером не найдена");
        }
        model.addAttribute("claimId", claimId);
        return "track";
    }
}
