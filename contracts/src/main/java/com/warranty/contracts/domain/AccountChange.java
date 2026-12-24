package com.warranty.contracts.domain;

import java.util.UUID;

public record AccountChange(UUID id, String username, String fullName, Role role, boolean enabled,
                            UUID engineerId, UUID customerId, String password, String confirmation) {}
