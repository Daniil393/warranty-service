package com.warranty.contracts.domain;

public enum NotificationStatus {
    SENT("Отправлено"),
    FAILED("Ошибка"),
    SKIPPED("Пропущено");

    private final String label;

    NotificationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
