package ru.stepan.sto.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

public final class Input {
    private Input() {
    }

    public static String text(String value, int limit, String field) {
        String result = optional(value, limit, field);
        if (result.isEmpty()) {
            throw new IllegalArgumentException("Заполните поле «" + field + "».");
        }
        return result;
    }

    public static String optional(String value, int limit, String field) {
        String result = value == null ? "" : value.strip();
        if (result.length() > limit) {
            throw new IllegalArgumentException("Поле «" + field + "» вмещает до " + limit + " символов.");
        }
        return result;
    }

    public static String name(String value, int limit, String field) {
        String result = text(value, limit, field);
        if (result.codePoints().noneMatch(Character::isLetter)) {
            throw new IllegalArgumentException("Поле «" + field + "» должно содержать буквы.");
        }
        return result;
    }

    public static String plate(String value) {
        String result = text(value, 20, "Госномер").toUpperCase(Locale.ROOT).replace(" ", "");
        if (!result.matches("[A-ZА-ЯЁ0-9-]{4,12}")
                || result.codePoints().noneMatch(Character::isLetter)
                || result.codePoints().noneMatch(Character::isDigit)) {
            throw new IllegalArgumentException("Проверьте госномер. Укажите от 4 до 12 символов, включая буквы и цифры.");
        }
        return result;
    }

    public static String phone(String value) {
        String result = optional(value, 50, "Телефон");
        if (result.isEmpty()) {
            return result;
        }
        if (!result.matches("\\+?[0-9() -]+") || !result.replaceAll("[^0-9]", "").matches("[0-9]{7,15}")) {
            throw new IllegalArgumentException("Укажите телефон из 7–15 цифр или оставьте поле пустым.");
        }
        return result;
    }

    public static LocalDate latestBookingDate(LocalDate today) {
        return today.plusYears(1);
    }

    public static BigDecimal money(BigDecimal value) {
        if (value == null || value.signum() < 0 || value.scale() > 2
                || value.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException("Укажите допустимую стоимость с точностью до двух знаков после запятой.");
        }
        return value;
    }
}
