package ru.stepan.sto.model;

public enum OrderStatus {
    NEW("Новая"), IN_PROGRESS("В работе"), COMPLETED("Завершена"), CANCELLED("Отменена");

    public final String label;

    OrderStatus(String label) {
        this.label = label;
    }
}
