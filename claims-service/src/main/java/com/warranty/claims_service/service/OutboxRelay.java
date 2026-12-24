package com.warranty.claims_service.service;

import com.warranty.contracts.event.ClaimStatusChangedEvent;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.TimeUnit;

@Component
public class OutboxRelay {
    private final EntityManager db;
    private final TransactionTemplate transactions;
    private final ObjectMapper json;
    private final RabbitTemplate rabbit;
    private final String exchange;
    private final String key;

    public OutboxRelay(EntityManager db, TransactionTemplate transactions, ObjectMapper json,
                       RabbitTemplate rabbit, @Value("${app.rabbit.exchange}") String exchange,
                       @Value("${app.rabbit.status-routing-key}") String key) {
        this.db = db;
        this.transactions = transactions;
        this.json = json;
        this.rabbit = rabbit;
        this.exchange = exchange;
        this.key = key;
    }

    @Scheduled(initialDelayString = "${app.outbox.initial-ms:3000}", fixedDelayString = "${app.outbox.delay-ms:3000}")
    public void flush() {
        for (int i = 0; i < 50; i++) {
            if (!Boolean.TRUE.equals(transactions.execute(tx -> sendNext()))) return;
        }
    }

    private boolean sendNext() {
        var rows = db.createQuery("select e from PendingEvent e order by e.id", PendingEvent.class)
                .setMaxResults(1).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
        if (rows.isEmpty()) return false;
        var row = rows.getFirst();
        var event = json.readValue(row.payload, ClaimStatusChangedEvent.class);
        var confirmation = new CorrelationData();
        rabbit.convertAndSend(exchange, key, event, message -> {
            message.getMessageProperties().setMessageId(row.eventId.toString());
            return message;
        }, confirmation);
        try {
            var result = confirmation.getFuture().get(5, TimeUnit.SECONDS);
            if (!result.isAck() || confirmation.getReturned() != null)
                throw new IllegalStateException("Unrouted or rejected event " + row.id);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrupted);
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException failure) {
            throw new IllegalStateException("Unconfirmed event " + row.id, failure);
        }
        db.remove(row);
        return true;
    }
}
