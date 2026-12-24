package com.warranty.repair_service.config;

import com.warranty.repair_service.persistence.EngineerEntity;
import com.warranty.repair_service.repository.EngineerRepository;
import com.warranty.repair_service.service.CustomerClient;
import com.warranty.contracts.domain.Role;
import com.warranty.contracts.domain.UserAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class DataInitializerTest {
    private final EngineerRepository engineers = mock(EngineerRepository.class);
    private final CustomerClient customers = mock(CustomerClient.class);
    private final DataInitializer initializer = new DataInitializer(engineers, customers);
    private final UserAccount account = new UserAccount("engineer", null, "Алексей Смирнов", Role.ENGINEER);
    private final EngineerEntity card = new EngineerEntity();

    @BeforeEach
    void populatedDatabase() {
        account.setId(UUID.randomUUID());
        card.setId(UUID.randomUUID());
        when(customers.demoEngineer()).thenReturn(account);
        when(engineers.count()).thenReturn(2L);
        when(engineers.findByFullNameAndServiceCenter("Алексей Смирнов", "СЦ «Пермь-Центр»"))
                .thenReturn(List.of(card));
    }

    @Test
    void linksExistingDemoCardOnceWithoutDuplicates() {
        initializer.run();
        account.setEngineerId(card.getId());
        when(engineers.existsById(card.getId())).thenReturn(true);
        initializer.run();
        verify(customers).linkDemoEngineer(card.getId());
        verify(engineers, never()).save(any());
    }

    @Test
    void restoresStaleLinkByUserIdEvenAfterRename() {
        account.setEngineerId(UUID.randomUUID());
        account.setFullName("Новое имя");
        when(engineers.findByUserId(account.getId())).thenReturn(List.of(card));
        initializer.run();
        verify(customers).linkDemoEngineer(card.getId());
    }

    @Test
    void doesNotOverrideExistingAssignment() {
        account.setEngineerId(UUID.randomUUID());
        when(engineers.existsById(account.getEngineerId())).thenReturn(true);
        initializer.run();
        verify(customers, never()).linkDemoEngineer(any());
    }

    @Test
    void neverTakesAnotherUsersCard() {
        when(customers.hasUserForEngineer(card.getId())).thenReturn(true);
        initializer.run();
        verify(customers, never()).linkDemoEngineer(any());
        assertThat(card.getUserId()).isNull();
    }

    @Test
    void skipsAmbiguousDemoCards() {
        when(engineers.findByFullNameAndServiceCenter(anyString(), anyString()))
                .thenReturn(List.of(card, new EngineerEntity()));
        initializer.run();
        verify(customers, never()).linkDemoEngineer(any());
    }
}
