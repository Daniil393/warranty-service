package com.warranty.repair_service.service;

import com.warranty.support.service.AuditService;
import com.warranty.repair_service.persistence.RepairCaseEntity;
import com.warranty.repair_service.repository.EngineerRepository;
import com.warranty.repair_service.repository.PartOrderRepository;
import com.warranty.repair_service.repository.RepairCaseRepository;
import com.warranty.contracts.domain.PartStatus;
import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.RepairCase;
import com.warranty.contracts.domain.RepairResult;
import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.service.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class RepairService {
    private final RepairCaseRepository repairRepository;
    private final EngineerRepository engineerRepository;
    private final PartOrderRepository partOrderRepository;
    private final ClaimsClient claimsClient;
    private final AuditService auditService;

    public RepairService(RepairCaseRepository repairRepository, EngineerRepository engineerRepository,
                         PartOrderRepository partOrderRepository, ClaimsClient claimsClient, AuditService auditService) {
        this.repairRepository = repairRepository;
        this.engineerRepository = engineerRepository;
        this.partOrderRepository = partOrderRepository;
        this.claimsClient = claimsClient;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<RepairCase> list(UUID engineerId) {
        var items = (engineerId == null ? repairRepository.findAllByOrderByStartedAtDesc()
                : repairRepository.findByEngineerIdOrderByStartedAtDesc(engineerId))
                .stream().map(RepairMapper::toDto).toList();
        if (!items.isEmpty()) {
            var waiting = partOrderRepository.waitingIds(List.of(PartStatus.ORDERED, PartStatus.IN_TRANSIT),
                    items.stream().map(RepairCase::getId).toList());
            items.forEach(item -> item.setWaitingForParts(waiting.contains(item.getId())));
        }
        return items;
    }

    @Transactional(readOnly = true)
    public RepairCase get(UUID id) { return RepairMapper.toDto(entity(id)); }

    @Transactional(readOnly = true)
    public RepairCase getByClaim(UUID claimId) {
        return repairRepository.findByClaimId(claimId).map(RepairMapper::toDto)
                .orElseThrow(() -> new NotFoundException("Ремонтный кейс не найден"));
    }

    @Transactional
    public RepairCase create(UUID claimId, UUID engineerId) {
        Claim claim = claimsClient.get(claimId);
        if (claim.getStatus() != ClaimStatus.DIAGNOSTICS || !engineerId.equals(claim.getAssignedEngineerId())) {
            throw new BusinessException("Кейс создаёт назначенный инженер на этапе диагностики");
        }
        if (repairRepository.findByClaimId(claimId).isPresent()) {
            throw new BusinessException("Ремонтный кейс по этой заявке уже существует");
        }
        RepairCaseEntity repair = new RepairCaseEntity();
        repair.setClaimId(claimId);
        repair.setEngineer(engineerRepository.findById(engineerId)
                .orElseThrow(() -> new NotFoundException("Инженер не найден")));
        RepairCase saved = RepairMapper.toDto(repairRepository.save(repair));
        auditService.info("Repair", "CREATE", "RepairCase", saved.getId(), "Создан ремонтный кейс");
        return saved;
    }

    @Transactional
    public RepairCase assign(UUID id, UUID engineerId) {
        RepairCaseEntity repair = entity(id);
        if (claimsClient.get(repair.getClaimId()).getStatus().isFinal()) {
            throw new BusinessException("Нельзя менять инженера завершённого ремонта");
        }
        repair.setEngineer(engineerRepository.findById(engineerId)
                .orElseThrow(() -> new NotFoundException("Инженер не найден")));
        RepairCase saved = RepairMapper.toDto(repairRepository.save(repair));
        auditService.info("Repair", "ASSIGN", "RepairCase", id, "Назначен инженер " + engineerId);
        return saved;
    }

    public RepairCase saveDiagnosis(UUID id, String diagnosis) {
        RepairCaseEntity repair = entity(id);
        ClaimStatus status = claimsClient.get(repair.getClaimId()).getStatus();
        if (status != ClaimStatus.DIAGNOSTICS && status != ClaimStatus.REPAIR) {
            throw new BusinessException("Диагноз можно изменить только на этапе диагностики или ремонта");
        }
        if (diagnosis == null || diagnosis.isBlank()) throw new BusinessException("Заполните диагноз");
        repair.setDiagnosis(diagnosis.trim());
        RepairCase saved = RepairMapper.toDto(repairRepository.saveAndFlush(repair));
        auditService.info("Repair", "DIAGNOSIS", "RepairCase", id, "Сохранён диагноз");
        if (status == ClaimStatus.DIAGNOSTICS) {
            claimsClient.changeStatus(repair.getClaimId(), ClaimStatus.REPAIR, "system", "Диагностика завершена");
        }
        return saved;
    }

    public RepairCase complete(UUID id, String workPerformed, RepairResult result, BigDecimal cost) {
        RepairCaseEntity repair = entity(id);
        if (claimsClient.get(repair.getClaimId()).getStatus() != ClaimStatus.REPAIR) {
            throw new BusinessException("Завершить можно только ремонт, находящийся в работе");
        }
        if (repair.getDiagnosis() == null || repair.getDiagnosis().isBlank()) throw new BusinessException("Сначала сохраните диагноз");
        if (result == null) throw new BusinessException("Укажите результат ремонта");
        if (cost != null && cost.signum() < 0) throw new BusinessException("Стоимость не может быть отрицательной");
        if (!partOrderRepository.waitingIds(List.of(PartStatus.ORDERED, PartStatus.IN_TRANSIT),
                List.of(id)).isEmpty()) throw new BusinessException("Дождитесь получения деталей или отмените заказ");
        repair.setWorkPerformed(workPerformed == null ? null : workPerformed.trim());
        repair.setResult(result);
        repair.setCost(cost == null ? BigDecimal.ZERO : cost);
        repair.setFinishedAt(LocalDateTime.now());
        RepairCase saved = RepairMapper.toDto(repairRepository.saveAndFlush(repair));
        auditService.info("Repair", "COMPLETE", "RepairCase", id, "Результат: " + result + "; стоимость: " + saved.getCost());
        claimsClient.changeStatus(repair.getClaimId(), ClaimStatus.TESTING, "system", "Ремонт завершён: " + result.getLabel());
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        RepairCaseEntity repair = entity(id);
        if (claimsClient.get(repair.getClaimId()).getStatus() != ClaimStatus.DIAGNOSTICS) {
            throw new BusinessException("Удалить можно только ремонтный кейс без сохранённого диагноза");
        }
        if (!partOrderRepository.findByRepairCaseIdOrderByOrderedAtDesc(id).isEmpty()) {
            throw new BusinessException("Сначала удалите заказы деталей");
        }
        repairRepository.delete(repair);
        auditService.info("Repair", "DELETE", "RepairCase", id, "Удалён ремонтный кейс");
    }

    private RepairCaseEntity entity(UUID id) {
        return repairRepository.findById(id).orElseThrow(() -> new NotFoundException("Ремонтный кейс не найден"));
    }
}
