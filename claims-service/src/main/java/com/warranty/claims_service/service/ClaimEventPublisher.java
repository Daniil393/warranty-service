package com.warranty.claims_service.service;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.event.ClaimStatusChangedEvent;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

@Component
public class ClaimEventPublisher {
    private final EntityManager db;
    private final ObjectMapper json;

    public ClaimEventPublisher(EntityManager db, ObjectMapper json) {
        this.db = db;
        this.json = json;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void deleted(Claim claim) {
        var event = new ClaimStatusChangedEvent(claim.getId(), claim.getCustomerId(), claim.getStatus(),
                null, null, null, null, LocalDateTime.now(), true);
        db.persist(new PendingEvent(json.writeValueAsString(event)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(Claim claim, ClaimStatus oldStatus, String actor, String comment) {
        var event = new ClaimStatusChangedEvent(claim.getId(), claim.getCustomerId(), oldStatus,
                claim.getStatus(), claim.getProduct() == null ? null : claim.getProduct().getModel(),
                actor, comment, LocalDateTime.now());
        db.persist(new PendingEvent(json.writeValueAsString(event)));
    }
}
