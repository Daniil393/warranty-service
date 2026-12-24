package com.warranty.contracts.domain;

public enum PartStatus {
    ORDERED("Заказана"),
    IN_TRANSIT("В пути"),
    RECEIVED("Получена"),
    CANCELLED("Отменена");

    private final String label;

    PartStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

}
