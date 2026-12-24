package com.warranty.contracts.domain;

public enum DocumentType {
    RECEIPT("Чек"),
    SERIAL_PHOTO("Фото серийного номера"),
    DEFECT_PHOTO("Фото дефекта"),
    WARRANTY_CARD("Гарантийный талон"),
    TECHNICAL_REPORT("Техническое заключение"),
    ACT("Акт выполненных работ");

    private final String label;

    DocumentType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
