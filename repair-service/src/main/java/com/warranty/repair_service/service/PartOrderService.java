package com.warranty.repair_service.service;

import com.warranty.support.service.AuditService;
import com.warranty.repair_service.persistence.PartOrderEntity;
import com.warranty.repair_service.persistence.RepairCaseEntity;
import com.warranty.repair_service.repository.PartOrderRepository;
import com.warranty.repair_service.repository.RepairCaseRepository;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.PartOrder;
import com.warranty.contracts.domain.PartStatus;
import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.service.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class PartOrderService {
    private final PartOrderRepository partOrderRepository;
    private final RepairCaseRepository repairRepository;
    private final ClaimsClient claimsClient;
    private final AuditService auditService;

    public PartOrderService(PartOrderRepository partOrderRepository, RepairCaseRepository repairRepository,
                            ClaimsClient claimsClient, AuditService auditService) {
        this.partOrderRepository = partOrderRepository;
        this.repairRepository = repairRepository;
        this.claimsClient = claimsClient;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PartOrder get(UUID id) { return RepairMapper.toDto(entity(id)); }

    @Transactional(readOnly = true)
    public List<PartOrder> forRepair(UUID repairId) {
        return partOrderRepository.findByRepairCaseIdOrderByOrderedAtDesc(repairId).stream().map(RepairMapper::toDto).toList();
    }

    @Transactional
    public PartOrder create(UUID repairId, String partName, String supplier, LocalDate expectedDate, BigDecimal cost) {
        RepairCaseEntity repair = repairRepository.findById(repairId)
                .orElseThrow(() -> new NotFoundException("Ремонтный кейс не найден"));
        if (claimsClient.get(repair.getClaimId()).getStatus() != ClaimStatus.REPAIR) {
            throw new BusinessException("Заказ детали доступен на этапе ремонта");
        }
        validate(partName, supplier, expectedDate, cost);
        PartOrderEntity order = new PartOrderEntity();
        order.setRepairCase(repair);
        order.setPartName(partName.trim());
        order.setSupplier(supplier.trim());
        order.setExpectedDate(expectedDate);
        order.setCost(cost == null ? BigDecimal.ZERO : cost);
        PartOrder saved = RepairMapper.toDto(partOrderRepository.save(order));
        auditService.info("Repair", "PART_ORDER_CREATE", "PartOrder", saved.getId(), "Заказана деталь для ремонта " + repairId);
        return saved;
    }

    @Transactional
    public PartOrder update(UUID id, String partName, String supplier, LocalDate expectedDate, BigDecimal cost) {
        PartOrderEntity order = entity(id);
        if (order.getStatus() != PartStatus.ORDERED) {
            throw new BusinessException("Редактировать можно только заказ в статусе «Заказана»");
        }
        validate(partName, supplier, expectedDate, cost);
        String oldValue = order.getSupplier() + "; " + order.getExpectedDate() + "; " + order.getCost();
        order.setPartName(partName.trim());
        order.setSupplier(supplier.trim());
        order.setExpectedDate(expectedDate);
        order.setCost(cost == null ? BigDecimal.ZERO : cost);
        PartOrder saved = RepairMapper.toDto(partOrderRepository.save(order));
        auditService.info("Repair", "PART_ORDER_UPDATE", "PartOrder", id,
                "Было: " + oldValue + "; стало: " + saved.getSupplier() + "; " + saved.getExpectedDate() + "; " + saved.getCost());
        return saved;
    }

    @Transactional
    public PartOrder changeStatus(UUID id, PartStatus newStatus) {
        PartOrderEntity order = entity(id);
        PartStatus oldStatus = order.getStatus();
        if (newStatus == null || !PartTransitions.allows(oldStatus, newStatus)) {
            auditService.warning("Repair", "INVALID_PART_TRANSITION", "PartOrder", id,
                    "Запрещённый переход " + oldStatus + " -> " + newStatus);
            throw new BusinessException("Недопустимый переход статуса заказа детали");
        }
        order.setStatus(newStatus);
        PartOrder saved = RepairMapper.toDto(partOrderRepository.save(order));
        auditService.info("Repair", "PART_ORDER_STATUS", "PartOrder", id, oldStatus + " -> " + newStatus);
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        PartOrderEntity order = entity(id);
        if (order.getStatus() != PartStatus.ORDERED && order.getStatus() != PartStatus.CANCELLED) {
            throw new BusinessException("Удалить можно только новый или отменённый заказ");
        }
        partOrderRepository.delete(order);
        auditService.info("Repair", "PART_ORDER_DELETE", "PartOrder", id, "Удалён заказ детали");
    }

    private PartOrderEntity entity(UUID id) {
        return partOrderRepository.findById(id).orElseThrow(() -> new NotFoundException("Заказ детали не найден"));
    }

    private void validate(String partName, String supplier, LocalDate expectedDate, BigDecimal cost) {
        if (partName == null || partName.isBlank() || supplier == null || supplier.isBlank()) {
            throw new BusinessException("Укажите наименование детали и поставщика");
        }
        if (expectedDate != null && expectedDate.isBefore(LocalDate.now())) {
            throw new BusinessException("Ожидаемая дата поставки не может быть в прошлом");
        }
        if (cost != null && cost.signum() < 0) throw new BusinessException("Стоимость детали не может быть отрицательной");
    }
}
