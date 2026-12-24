package com.warranty.repair_service.service;

import com.warranty.support.service.AuditService;
import com.warranty.repair_service.persistence.EngineerEntity;
import com.warranty.repair_service.repository.EngineerRepository;
import com.warranty.repair_service.repository.RepairCaseRepository;
import com.warranty.contracts.domain.Engineer;
import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.service.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class EngineerService {
    private final EngineerRepository engineerRepository;
    private final RepairCaseRepository repairCaseRepository;
    private final CustomerClient customerClient;
    private final AuditService auditService;

    public EngineerService(EngineerRepository engineerRepository, RepairCaseRepository repairCaseRepository,
                           CustomerClient customerClient, AuditService auditService) {
        this.engineerRepository = engineerRepository;
        this.repairCaseRepository = repairCaseRepository;
        this.customerClient = customerClient;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Engineer> list() {
        return engineerRepository.findAllByOrderByFullNameAsc().stream().map(RepairMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public Engineer get(UUID id) { return RepairMapper.toDto(entity(id)); }

    @Transactional
    public Engineer create(Engineer data) {
        EngineerEntity entity = new EngineerEntity();
        copy(data, entity);
        normalize(entity);
        Engineer saved = RepairMapper.toDto(engineerRepository.save(entity));
        auditService.info("Repair", "CREATE", "Engineer", saved.getId(), "Добавлен инженер");
        return saved;
    }

    @Transactional
    public Engineer update(UUID id, Engineer data) {
        EngineerEntity engineer = entity(id);
        copy(data, engineer);
        normalize(engineer);
        Engineer saved = RepairMapper.toDto(engineerRepository.save(engineer));
        auditService.info("Repair", "UPDATE", "Engineer", id, "Обновлены данные инженера");
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        EngineerEntity engineer = entity(id);
        if (repairCaseRepository.existsByEngineerId(id) || customerClient.hasUserForEngineer(id)) {
            throw new BusinessException("Инженер назначен на ремонт или связан с учётной записью");
        }
        engineerRepository.delete(engineer);
        auditService.info("Repair", "DELETE", "Engineer", id, "Удалён инженер");
    }

    private EngineerEntity entity(UUID id) {
        return engineerRepository.findById(id).orElseThrow(() -> new NotFoundException("Инженер не найден"));
    }

    private void copy(Engineer data, EngineerEntity entity) {
        entity.setFullName(data.getFullName());
        entity.setServiceCenter(data.getServiceCenter());
        entity.setSpecialization(data.getSpecialization());
    }

    private void normalize(EngineerEntity engineer) {
        engineer.setFullName(engineer.getFullName() == null ? null : engineer.getFullName().trim());
        engineer.setServiceCenter(engineer.getServiceCenter() == null ? null : engineer.getServiceCenter().trim());
        engineer.setSpecialization(engineer.getSpecialization() == null ? null : engineer.getSpecialization().trim());
    }
}
