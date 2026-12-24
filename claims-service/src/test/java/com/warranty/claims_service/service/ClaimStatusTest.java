package com.warranty.claims_service.service;

import com.warranty.contracts.domain.ClaimStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Допустимые переходы статусов заявки")
class ClaimStatusTest {

    @ParameterizedTest
    @MethodSource("allowedTransitions")
    void canTransitionTo_WhenTransitionIsAllowed_ReturnsTrue(ClaimStatus source, ClaimStatus target) {
        boolean result = ClaimTransitions.allows(source, target);

        assertThat(result).isTrue();
    }

    @ParameterizedTest
    @MethodSource("forbiddenTransitions")
    void canTransitionTo_WhenTransitionIsForbidden_ReturnsFalse(ClaimStatus source, ClaimStatus target) {
        boolean result = ClaimTransitions.allows(source, target);

        assertThat(result).isFalse();
    }

    @Test
    void canTransitionTo_WhenTargetIsNull_ReturnsFalse() {
        boolean result = ClaimTransitions.allows(ClaimStatus.NEW, null);

        assertThat(result).isFalse();
    }

    @Test
    void isFinal_WhenStatusIsTerminal_ReturnsTrue() {
        assertThat(ClaimStatus.CLOSED.isFinal()).isTrue();
        assertThat(ClaimStatus.REJECTED.isFinal()).isTrue();
        assertThat(ClaimStatus.CANCELLED.isFinal()).isTrue();
    }

    @Test
    void isFinal_WhenStatusIsActive_ReturnsFalse() {
        assertThat(ClaimStatus.NEW.isFinal()).isFalse();
        assertThat(ClaimStatus.DIAGNOSTICS.isFinal()).isFalse();
        assertThat(ClaimStatus.READY.isFinal()).isFalse();
    }

    private static Stream<Arguments> allowedTransitions() {
        return Stream.of(
                Arguments.of(ClaimStatus.NEW, ClaimStatus.CHECKING),
                Arguments.of(ClaimStatus.NEW, ClaimStatus.CANCELLED),
                Arguments.of(ClaimStatus.CHECKING, ClaimStatus.DIAGNOSTICS),
                Arguments.of(ClaimStatus.CHECKING, ClaimStatus.REJECTED),
                Arguments.of(ClaimStatus.CHECKING, ClaimStatus.CANCELLED),
                Arguments.of(ClaimStatus.DIAGNOSTICS, ClaimStatus.REPAIR),
                Arguments.of(ClaimStatus.REPAIR, ClaimStatus.TESTING),
                Arguments.of(ClaimStatus.TESTING, ClaimStatus.READY),
                Arguments.of(ClaimStatus.TESTING, ClaimStatus.REPAIR),
                Arguments.of(ClaimStatus.READY, ClaimStatus.CLOSED)
        );
    }

    private static Stream<Arguments> forbiddenTransitions() {
        return Stream.of(
                Arguments.of(ClaimStatus.NEW, ClaimStatus.CLOSED),
                Arguments.of(ClaimStatus.CHECKING, ClaimStatus.REPAIR),
                Arguments.of(ClaimStatus.DIAGNOSTICS, ClaimStatus.CLOSED),
                Arguments.of(ClaimStatus.DIAGNOSTICS, ClaimStatus.CANCELLED),
                Arguments.of(ClaimStatus.REPAIR, ClaimStatus.READY),
                Arguments.of(ClaimStatus.READY, ClaimStatus.REPAIR),
                Arguments.of(ClaimStatus.CLOSED, ClaimStatus.NEW),
                Arguments.of(ClaimStatus.CANCELLED, ClaimStatus.CHECKING)
        );
    }
}
