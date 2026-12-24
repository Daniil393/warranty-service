package com.warranty.contracts.domain;

public enum ClaimStatus {
    NEW("Новая"),
    CHECKING("На рассмотрении"),
    REJECTED("Отклонена"),
    DIAGNOSTICS("На диагностике"),
    REPAIR("В ремонте"),
    TESTING("Проверка"),
    READY("Готова к выдаче"),
    CLOSED("Завершена"),
    CANCELLED("Отменена");

    private final String label;

    ClaimStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean canCustomerCancel() {
        return this == NEW || this == CHECKING;
    }

    public boolean isFinal() {
        return this == CLOSED || this == REJECTED || this == CANCELLED;
    }
}
