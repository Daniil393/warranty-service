package com.warranty.contracts.domain;

public enum Role {
    ADMIN("Администратор"),
    MANAGER("Руководитель"),
    ENGINEER("Инженер"),
    OPERATOR("Оператор поддержки"),
    CUSTOMER("Клиент"),
    DEALER("Дилер");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
