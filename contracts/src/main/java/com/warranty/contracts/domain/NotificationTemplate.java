package com.warranty.contracts.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public class NotificationTemplate {
    private UUID id;
    @NotBlank(message = "Укажите событие")
    @Size(max = 100)
    private String eventType;
    @NotNull
    private NotificationChannel channel;
    @Size(max = 255)
    private String subject;
    @NotBlank(message = "Укажите текст шаблона")
    @Size(max = 2000)
    private String bodyTemplate;
    private boolean active = true;

    public NotificationTemplate() {
    }

    public NotificationTemplate(String eventType, NotificationChannel channel, String subject, String bodyTemplate) {
        this.eventType = eventType;
        this.channel = channel;
        this.subject = subject;
        this.bodyTemplate = bodyTemplate;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public NotificationChannel getChannel() { return channel; }
    public void setChannel(NotificationChannel channel) { this.channel = channel; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getBodyTemplate() { return bodyTemplate; }
    public void setBodyTemplate(String bodyTemplate) { this.bodyTemplate = bodyTemplate; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
