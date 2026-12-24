package com.warranty.claims_service.service;

import jakarta.persistence.*;

@Entity
@Table(name = "claim_outbox")
class PendingEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false, unique = true)
    java.util.UUID eventId = java.util.UUID.randomUUID();

    @Column(nullable = false, columnDefinition = "text")
    String payload;

    protected PendingEvent() {}

    PendingEvent(String payload) {
        this.payload = payload;
    }
}
