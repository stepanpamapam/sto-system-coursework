package ru.stepan.sto.service;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InputTests {
    @Test
    void trimsTextAndTreatsAnAbsentCommentAsEmpty() {
        assertEquals("Лада", Input.text(" Лада ", 4, "Марка"));
        assertEquals("", Input.optional(null, 10, "Комментарий"));
    }

    @Test
    void rejectsBlankRequiredTextAndAnOverlongValue() {
        assertThrows(IllegalArgumentException.class, () -> Input.text("  ", 10, "Марка"));
        assertThrows(IllegalArgumentException.class, () -> Input.optional("1234", 3, "Телефон"));
    }

    @Test
    void checksPricePrecisionAndRange() {
        assertEquals(new BigDecimal("1500.50"), Input.money(new BigDecimal("1500.50")));
        assertThrows(IllegalArgumentException.class, () -> Input.money(null));
        assertThrows(IllegalArgumentException.class, () -> Input.money(new BigDecimal("-0.01")));
        assertThrows(IllegalArgumentException.class, () -> Input.money(new BigDecimal("1.234")));
        assertThrows(IllegalArgumentException.class, () -> Input.money(new BigDecimal("10000000000.00")));
    }
}
