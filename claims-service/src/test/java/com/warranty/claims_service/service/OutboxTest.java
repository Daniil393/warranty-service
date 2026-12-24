package com.warranty.claims_service.service;

import com.warranty.contracts.domain.Claim;
import jakarta.persistence.EntityManager;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import static org.assertj.core.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.util.UUID;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:events;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "app.outbox.initial-ms=3600000"
})
class OutboxTest {
    @Autowired ClaimEventPublisher publisher;
    @Autowired OutboxRelay relay;
    @Autowired TransactionTemplate tx;
    @Autowired EntityManager db;
    @MockitoBean RabbitTemplate rabbit;

    long count() {
        return db.createQuery("select count(e) from PendingEvent e", Long.class).getSingleResult();
    }

    @Test
    void rollbackAndBrokerFailureThenConfirmation() {
        Claim claim = new Claim();
        claim.setId(UUID.randomUUID());
        tx.executeWithoutResult(status -> {
            publisher.deleted(claim);
            status.setRollbackOnly();
        });
        assertThat(count()).isZero();
        tx.executeWithoutResult(status -> publisher.publish(claim, null, "client", null));
        doThrow(new IllegalStateException("offline")).doAnswer(call -> {
            CorrelationData data = call.getArgument(4);
            data.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbit).convertAndSend(anyString(), anyString(), any(Object.class),
                any(MessagePostProcessor.class), any(CorrelationData.class));
        assertThatThrownBy(relay::flush).hasMessage("offline");
        assertThat(count()).isOne();
        relay.flush();
        assertThat(count()).isZero();
    }
}
