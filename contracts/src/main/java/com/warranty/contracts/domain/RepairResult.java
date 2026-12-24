package com.warranty.contracts.domain;

public enum RepairResult {
    REPAIRED("Отремонтирован"),
    REPLACED("Заменён"),
    UNREPAIRABLE("Не подлежит ремонту");

    private final String label;

    RepairResult(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
