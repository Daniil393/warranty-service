package com.warranty.claims_service.service;

import com.warranty.support.service.AuditService;
import com.warranty.claims_service.persistence.IssueTypeEntity;
import com.warranty.claims_service.repository.ClaimRepository;
import com.warranty.claims_service.repository.IssueTypeRepository;
import com.warranty.contracts.domain.IssueType;
import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.service.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class IssueTypeService {
    private final IssueTypeRepository issueTypeRepository;
    private final ClaimRepository claimRepository;
    private final AuditService auditService;

    public IssueTypeService(IssueTypeRepository issueTypeRepository, ClaimRepository claimRepository,
                            AuditService auditService) {
        this.issueTypeRepository = issueTypeRepository;
        this.claimRepository = claimRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<IssueType> list() {
        return issueTypeRepository.findAllByOrderByNameAsc().stream().map(ClaimMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<IssueType> active() {
        return issueTypeRepository.findByActiveTrueOrderByNameAsc().stream().map(ClaimMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public IssueType get(UUID id) { return ClaimMapper.toDto(entity(id)); }

    @Transactional
    public IssueType create(IssueType data) {
        IssueTypeEntity entity = new IssueTypeEntity();
        copy(data, entity);
        normalize(entity);
        checkUnique(entity, null);
        IssueType saved = ClaimMapper.toDto(issueTypeRepository.save(entity));
        auditService.info("Dictionary", "CREATE", "IssueType", saved.getId(), "Добавлен тип неисправности");
        return saved;
    }

    @Transactional
    public IssueType update(UUID id, IssueType data) {
        IssueTypeEntity issueType = entity(id);
        copy(data, issueType);
        normalize(issueType);
        checkUnique(issueType, id);
        IssueType saved = ClaimMapper.toDto(issueTypeRepository.save(issueType));
        auditService.info("Dictionary", "UPDATE", "IssueType", id, "Обновлён тип неисправности");
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        IssueTypeEntity issueType = entity(id);
        boolean used = claimRepository.findAll().stream().anyMatch(claim -> claim.getIssueType().equalsIgnoreCase(issueType.getName()));
        if (used) throw new BusinessException("Тип используется в заявках. Снимите признак «Активен» вместо удаления");
        issueTypeRepository.delete(issueType);
        auditService.info("Dictionary", "DELETE", "IssueType", id, "Удалён тип неисправности");
    }

    private IssueTypeEntity entity(UUID id) {
        return issueTypeRepository.findById(id).orElseThrow(() -> new NotFoundException("Тип неисправности не найден"));
    }

    private void copy(IssueType data, IssueTypeEntity entity) {
        entity.setName(data.getName());
        entity.setDescription(data.getDescription());
        entity.setActive(data.isActive());
    }

    private void normalize(IssueTypeEntity data) {
        data.setName(data.getName() == null ? null : data.getName().trim());
        data.setDescription(data.getDescription() == null ? null : data.getDescription().trim());
    }

    private void checkUnique(IssueTypeEntity data, UUID excludedId) {
        issueTypeRepository.findByNameIgnoreCase(data.getName()).ifPresent(existing -> {
            if (!existing.getId().equals(excludedId)) throw new BusinessException("Такой тип неисправности уже существует");
        });
    }
}
