package com.warranty.contracts.domain;

import java.time.LocalDateTime;
import java.util.UUID;

public class NotificationLog {
    private UUID id;
    private UUID claimId;
    private Claim claim;
    private NotificationChannel channel;
    private String recipient;
    private NotificationStatus status;
    private LocalDateTime sentAt;
    private String message;
    private int attempts;

    public NotificationLog() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getClaimId() { return claimId; }
    public void setClaimId(UUID claimId) { this.claimId = claimId; }
    public Claim getClaim() { return claim; }
    public void setClaim(Claim claim) {
        this.claim = claim;
        this.claimId = claim == null ? null : claim.getId();
    }
    public NotificationChannel getChannel() { return channel; }
    public void setChannel(NotificationChannel channel) { this.channel = channel; }
    public String getRecipient() { return recipient; }
    public void setRecipient(String recipient) { this.recipient = recipient; }
    public NotificationStatus getStatus() { return status; }
    public void setStatus(NotificationStatus status) { this.status = status; }
    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
}
