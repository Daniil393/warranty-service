package com.warranty.api_gateway.web;

import com.warranty.contracts.domain.AuditLog;
import com.warranty.support.service.AuditService;
import com.warranty.api_gateway.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Controller
@RequestMapping("/audit")
public class AuditController {
    private final AuditService auditService;
    private final ReportService reportService;

    public AuditController(AuditService auditService, ReportService reportService) {
        this.auditService = auditService;
        this.reportService = reportService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       @RequestParam(required = false) String actor,
                       @RequestParam(required = false) String action,
                       @RequestParam(required = false) String entityType,
                       Model model) {
        model.addAttribute("entries", filter(from, to, actor, action, entityType));
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("actor", actor);
        model.addAttribute("action", action);
        model.addAttribute("entityType", entityType);
        return "audit/list";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                         @RequestParam(required = false) String actor,
                                         @RequestParam(required = false) String action,
                                         @RequestParam(required = false) String entityType) {
        byte[] content = reportService.exportAudit(filter(from, to, actor, action, entityType));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=audit-log.xlsx")
                .contentLength(content.length)
                .body(content);
    }

    private List<AuditLog> filter(LocalDate from, LocalDate to, String actor, String action, String entityType) {
        return auditService.list().stream()
                .filter(entry -> from == null || !entry.getCreatedAt().isBefore(from.atStartOfDay()))
                .filter(entry -> to == null || !entry.getCreatedAt().isAfter(to.atTime(LocalTime.MAX)))
                .filter(entry -> actor == null || actor.isBlank() || entry.getActor().toLowerCase().contains(actor.trim().toLowerCase()))
                .filter(entry -> action == null || action.isBlank() || entry.getAction().equalsIgnoreCase(action.trim()))
                .filter(entry -> entityType == null || entityType.isBlank() || entry.getEntityType().equalsIgnoreCase(entityType.trim()))
                .toList();
    }
}
