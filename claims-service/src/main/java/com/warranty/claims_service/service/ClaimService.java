package com.warranty.claims_service.service;

import com.warranty.support.service.AuditService;
import com.warranty.claims_service.patterns.ClaimBuilder;
import com.warranty.claims_service.persistence.ClaimEntity;
import com.warranty.claims_service.persistence.ClaimStatusLogEntity;
import com.warranty.claims_service.repository.ClaimRepository;
import com.warranty.claims_service.repository.ClaimStatusLogRepository;
import com.warranty.claims_service.repository.IssueTypeRepository;
import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.ClaimStatusLog;
import com.warranty.contracts.domain.Product;
import com.warranty.contracts.domain.RepairCase;
import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.service.NotFoundException;
import com.warranty.contracts.service.WarrantyAssessment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ClaimService {
    @org.springframework.beans.factory.annotation.Value("${app.sla-hours:72}")
    private int slaHours = 72;

    private final ClaimRepository claimRepository;
    private final ClaimStatusLogRepository statusLogRepository;
    private final IssueTypeRepository issueTypeRepository;
    private final WarrantyClient warrantyClient;
    private final RepairClient repairClient;
    private final DocumentClient documentClient;
    private final ClaimEventPublisher eventPublisher;
    private final AuditService auditService;

    public ClaimService(ClaimRepository claimRepository, ClaimStatusLogRepository statusLogRepository,
                        IssueTypeRepository issueTypeRepository, WarrantyClient warrantyClient,
                        RepairClient repairClient, DocumentClient documentClient,
                        ClaimEventPublisher eventPublisher,
                        AuditService auditService) {
        this.claimRepository = claimRepository;
        this.statusLogRepository = statusLogRepository;
        this.issueTypeRepository = issueTypeRepository;
        this.warrantyClient = warrantyClient;
        this.repairClient = repairClient;
        this.documentClient = documentClient;
        this.eventPublisher = eventPublisher;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Claim> list(ClaimStatus status, String query, UUID customerId, UUID engineerId) {
        var owners = engineerId == null ? java.util.Map.<UUID, UUID>of() : repairClient.list(null).stream()
                .collect(Collectors.toMap(RepairCase::getClaimId, RepairCase::getEngineerId));
        String needle = query == null || query.isBlank() ? null : query.trim().toLowerCase(Locale.ROOT);
        var items = claimRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(claim -> status == null || claim.getStatus() == status)
                .filter(claim -> customerId == null || claim.getCustomerId().equals(customerId))
                .filter(claim -> engineerId == null || engineerId.equals(
                        owners.getOrDefault(claim.getId(), claim.getAssignedEngineerId())))
                .map(this::enrich)
                .filter(claim -> needle == null || matches(claim, needle))
                .toList();
        if (!items.isEmpty() && (customerId != null || engineerId != null)) {
            var byId = items.stream().collect(Collectors.toMap(Claim::getId, item -> item));
            statusLogRepository.latestChanges(List.copyOf(byId.keySet()))
                    .forEach(change -> byId.get(change.getClaimId()).setStatusChangedAt(change.getChangedAt()));
        }
        return items;
    }

    @Transactional(readOnly = true)
    public Claim get(UUID id) {
        return enrich(entity(id));
    }

    @Transactional(readOnly = true)
    public Claim summary(UUID id) {
        return ClaimMapper.toDto(entity(id));
    }

    @Transactional
    public Claim create(UUID productId, String issueType, String description, String actor) {
        Product product = warrantyClient.getProduct(productId);
        validateIssueType(issueType);
        WarrantyAssessment assessment = warrantyClient.check(product.getSerialNumber(), issueType);
        ClaimEntity claim = new ClaimBuilder().product(product).issueType(issueType)
                .description(description).warrantyDecision(assessment).build();
        claim = claimRepository.save(claim);
        addLog(claim, null, ClaimStatus.NEW, actor, "Заявка создана");
        eventPublisher.publish(enrich(claim), null, actor, "Заявка создана");
        changeStatus(claim.getId(), ClaimStatus.CHECKING, "system", assessment.reason());
        return get(claim.getId());
    }

    @Transactional
    public Claim update(UUID id, String issueType, String description) {
        ClaimEntity claim = entity(id);
        if (claim.getStatus() != ClaimStatus.CHECKING && claim.getStatus() != ClaimStatus.NEW) {
            throw new BusinessException("Редактировать заявку можно только на этапе первичной проверки");
        }
        validateIssueType(issueType);
        Product product = warrantyClient.getProduct(claim.getProductId());
        WarrantyAssessment assessment = warrantyClient.check(product.getSerialNumber(), issueType);
        String oldValue = claim.getIssueType() + "; " + claim.getDescription() + "; " + claim.isWarranty();
        claim.setIssueType(issueType.trim());
        claim.setDescription(description == null ? null : description.trim());
        claim.setWarranty(assessment.warranty());
        claim.setWarrantyReason(assessment.reason());
        Claim saved = enrich(claimRepository.save(claim));
        auditService.info("Claim", "UPDATE", "Claim", id,
                "Было: " + oldValue + "; стало: " + saved.getIssueType() + "; " + saved.getDescription() + "; " + saved.isWarranty());
        return saved;
    }

    @Transactional
    public Claim dispatch(UUID id, UUID engineerId, String actor) {
        ClaimEntity claim = entity(id);
        if (engineerId == null || (claim.getStatus() != ClaimStatus.CHECKING
                && claim.getStatus() != ClaimStatus.DIAGNOSTICS) || repairClient.getByClaim(id) != null)
            throw new BusinessException("Назначение возможно только до создания ремонтного кейса");
        claim.setAssignedEngineerId(engineerId);
        auditService.info("Claim", "ASSIGN", "Claim", id, "Назначен инженер " + engineerId);
        if (claim.getStatus() == ClaimStatus.CHECKING)
            return changeStatus(id, ClaimStatus.DIAGNOSTICS, actor, "Назначен инженер " + engineerId);
        return enrich(claimRepository.save(claim));
    }

    @Transactional
    public Claim changeStatus(UUID id, ClaimStatus newStatus, String actor, String comment) {
        return changeStatus(id, newStatus, actor, comment, false);
    }

    @Transactional
    public Claim changeStatus(UUID id, ClaimStatus newStatus, String actor, String comment, boolean customer) {
        ClaimEntity claim = entity(id);
        ClaimStatus oldStatus = claim.getStatus();
        if (newStatus == null || oldStatus == newStatus) throw new BusinessException("Выберите новый статус");
        if (!ClaimTransitions.allows(oldStatus, newStatus)) {
            auditService.warning("Claim", "INVALID_TRANSITION", "Claim", id,
                    "Запрещённый переход " + oldStatus + " -> " + newStatus);
            throw new BusinessException("Переход «" + oldStatus.getLabel() + "» → «" + newStatus.getLabel() + "» запрещён");
        }
        if (newStatus == ClaimStatus.DIAGNOSTICS && claim.getAssignedEngineerId() == null)
            throw new BusinessException("Назначьте инженера");
        if (newStatus == ClaimStatus.CLOSED) {
            RepairCase repair = repairClient.getByClaim(id);
            if (repair == null || repair.getResult() == null)
                throw new BusinessException("Отсутствует результат ремонта");
            if (repair.getResult() == com.warranty.contracts.domain.RepairResult.UNREPAIRABLE
                    && (comment == null || comment.isBlank()))
                throw new BusinessException("Укажите дальнейшее решение по неремонтопригодному товару");
            if (!documentClient.hasAct(id)) throw new BusinessException("Перед выдачей приложите акт выполненных работ");
        }
        if ((newStatus == ClaimStatus.REJECTED || newStatus == ClaimStatus.CANCELLED && !customer
                || oldStatus == ClaimStatus.TESTING && newStatus == ClaimStatus.REPAIR)
                && (comment == null || comment.isBlank())) {
            throw new BusinessException("Для этого перехода обязателен комментарий");
        }
        if (oldStatus == ClaimStatus.DIAGNOSTICS && newStatus == ClaimStatus.REPAIR) {
            RepairCase repair = repairClient.getByClaim(id);
            if (repair == null) throw new BusinessException("Сначала создайте ремонтный кейс");
            if (repair.getDiagnosis() == null || repair.getDiagnosis().isBlank()) {
                throw new BusinessException("Сначала сохраните диагноз");
            }
        }
        if (oldStatus == ClaimStatus.REPAIR && newStatus == ClaimStatus.TESTING) {
            RepairCase repair = repairClient.getByClaim(id);
            if (repair == null) throw new BusinessException("Сначала создайте ремонтный кейс");
            if (repair.getResult() == null) throw new BusinessException("Нельзя перейти к проверке без результата ремонта");
        }
        claim.setStatus(newStatus);
        if (newStatus.isFinal()) claim.setClosedAt(LocalDateTime.now());
        claim = claimRepository.save(claim);
        addLog(claim, oldStatus, newStatus, actor, comment == null || comment.isBlank() ? null : comment.trim());
        Claim saved = enrich(claim);
        eventPublisher.publish(saved, oldStatus, actor, comment);
        auditService.info("Claim", "STATUS_CHANGE", "Claim", id, oldStatus + " -> " + newStatus);
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        ClaimEntity claim = entity(id);
        if (claim.getStatus() != ClaimStatus.NEW && claim.getStatus() != ClaimStatus.CANCELLED
                && claim.getStatus() != ClaimStatus.REJECTED) {
            throw new BusinessException("Удалить можно только новую, отменённую или отклонённую заявку");
        }
        if (repairClient.getByClaim(id) != null) throw new BusinessException("Нельзя удалить заявку с ремонтным кейсом");
        documentClient.deleteAllForClaim(id);
        eventPublisher.deleted(ClaimMapper.toDto(claim));
        statusLogRepository.deleteByClaimId(id);
        claimRepository.delete(claim);
        auditService.info("Claim", "DELETE", "Claim", id, "Удалена заявка");
    }

    @Transactional(readOnly = true)
    public List<ClaimStatusLog> history(UUID claimId) {
        return statusLogRepository.findByClaimIdOrderByChangedAtAsc(claimId).stream().map(ClaimMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public boolean existsForProduct(UUID productId) {
        return claimRepository.existsByProductId(productId);
    }

    public boolean isSlaBreached(Claim claim, int slaHours) {
        return ClaimSla.exceeded(claim, slaHours, LocalDateTime.now());
    }

    private ClaimEntity entity(UUID id) {
        return claimRepository.findById(id).orElseThrow(() -> new NotFoundException("Заявка не найдена"));
    }

    private Claim enrich(ClaimEntity entity) {
        Claim dto = ClaimMapper.toDto(entity);
        Product product = warrantyClient.getProduct(entity.getProductId());
        if (dto.getCreatedAt() != null) {
            dto.setDueAt(dto.getCreatedAt().plusHours(slaHours));
            dto.setOverdue(!dto.getStatus().isFinal() && isSlaBreached(dto, slaHours));
        }
        dto.setProduct(product);
        dto.setCustomer(product.getCustomer());
        return dto;
    }

    private void addLog(ClaimEntity claim, ClaimStatus oldStatus, ClaimStatus newStatus, String actor, String comment) {
        ClaimStatusLogEntity entry = new ClaimStatusLogEntity();
        entry.setClaim(claim);
        entry.setOldStatus(oldStatus);
        entry.setNewStatus(newStatus);
        entry.setChangedBy(actor);
        entry.setComment(comment);
        statusLogRepository.save(entry);
    }

    private void validateIssueType(String issueType) {
        if (issueType == null || issueType.isBlank()) throw new BusinessException("Выберите тип неисправности");
        boolean exists = issueTypeRepository.findByNameIgnoreCase(issueType.trim())
                .filter(IssueTypeEntityMapping::active).isPresent();
        if (!exists) throw new BusinessException("Выберите активный тип неисправности из справочника");
    }

    private boolean matches(Claim claim, String needle) {
        return claim.getId().toString().toLowerCase(Locale.ROOT).contains(needle)
                || contains(claim.getIssueType(), needle)
                || claim.getProduct() != null && (contains(claim.getProduct().getModel(), needle)
                || contains(claim.getProduct().getSerialNumber(), needle))
                || claim.getCustomer() != null && contains(claim.getCustomer().getFullName(), needle);
    }

    private boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private static final class IssueTypeEntityMapping {
        private static boolean active(com.warranty.claims_service.persistence.IssueTypeEntity entity) {
            return entity.isActive();
        }
    }
}
