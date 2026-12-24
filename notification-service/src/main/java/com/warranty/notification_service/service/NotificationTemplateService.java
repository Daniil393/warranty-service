package com.warranty.notification_service.service;
import com.warranty.contracts.service.NotFoundException;
import com.warranty.contracts.service.BusinessException;

import com.warranty.support.service.AuditService;

import com.warranty.contracts.domain.NotificationTemplate;
import com.warranty.notification_service.persistence.NotificationTemplateEntity;
import com.warranty.notification_service.repository.NotificationTemplateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationTemplateService {
    private final NotificationTemplateRepository templateRepository;
    private final AuditService auditService;

    public NotificationTemplateService(NotificationTemplateRepository templateRepository, AuditService auditService) {
        this.templateRepository = templateRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<NotificationTemplate> list() {
        return templateRepository.findAllByOrderByEventTypeAscChannelAsc().stream().map(NotificationMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public NotificationTemplate get(UUID id) { return NotificationMapper.toDto(entity(id)); }

    @Transactional
    public NotificationTemplate create(NotificationTemplate data) {
        NotificationTemplateEntity entity = new NotificationTemplateEntity();
        copy(data, entity);
        normalize(entity);
        checkUnique(entity, null);
        NotificationTemplate saved = NotificationMapper.toDto(templateRepository.save(entity));
        auditService.info("Notification", "CREATE", "NotificationTemplate", saved.getId(), "Создан шаблон");
        return saved;
    }

    @Transactional
    public NotificationTemplate update(UUID id, NotificationTemplate data) {
        NotificationTemplateEntity template = entity(id);
        copy(data, template);
        normalize(template);
        checkUnique(template, id);
        NotificationTemplate saved = NotificationMapper.toDto(templateRepository.save(template));
        auditService.info("Notification", "UPDATE", "NotificationTemplate", id, "Обновлён шаблон");
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        NotificationTemplateEntity template = entity(id);
        templateRepository.delete(template);
        auditService.info("Notification", "DELETE", "NotificationTemplate", id, "Удалён шаблон");
    }

    private NotificationTemplateEntity entity(UUID id) {
        return templateRepository.findById(id).orElseThrow(() -> new NotFoundException("Шаблон уведомления не найден"));
    }

    private void copy(NotificationTemplate data, NotificationTemplateEntity entity) {
        entity.setEventType(data.getEventType());
        entity.setChannel(data.getChannel());
        entity.setSubject(data.getSubject());
        entity.setBodyTemplate(data.getBodyTemplate());
        entity.setActive(data.isActive());
    }

    private void normalize(NotificationTemplateEntity data) {
        data.setEventType(data.getEventType() == null ? null : data.getEventType().trim().toUpperCase());
        data.setSubject(data.getSubject() == null ? null : data.getSubject().trim());
        data.setBodyTemplate(data.getBodyTemplate() == null ? null : data.getBodyTemplate().trim());
    }

    private void checkUnique(NotificationTemplateEntity data, UUID excludedId) {
        templateRepository.findByEventTypeIgnoreCaseAndChannel(data.getEventType(), data.getChannel()).ifPresent(existing -> {
            if (!existing.getId().equals(excludedId)) throw new BusinessException("Шаблон для этого события и канала уже существует");
        });
    }
}
