package ru.stepan.sto.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@ControllerAdvice(annotations = Controller.class)
public class ViewErrors {
    private static final Logger log = LoggerFactory.getLogger(ViewErrors.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public String validation(IllegalArgumentException exception, Model model, HttpServletResponse response) {
        return problem(response, model, 400, exception.getMessage());
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, ServletRequestBindingException.class})
    public String invalidValues(Model model, HttpServletResponse response) {
        return problem(response, model, 400, "Проверьте обязательные поля, формат даты и числа.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String conflict(Model model, HttpServletResponse response) {
        log.warn("Изменение отклонено из-за ограничения целостности БД");
        return problem(response, model, 409, "Запись связана с другими данными или такое значение уже существует.");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public String edited(Model model, HttpServletResponse response) {
        log.warn("Изменение заявки отклонено из-за конфликта версий");
        return problem(response, model, 409, "Заявка была изменена. Откройте её заново.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public String status(ResponseStatusException exception, Model model, HttpServletResponse response) {
        int status = exception.getStatusCode().value();
        return problem(response, model, status, status == 404 ? "Запись не найдена." : "Доступ запрещён.");
    }

    private String problem(HttpServletResponse response, Model model, int status, String message) {
        response.setStatus(status);
        model.addAttribute("message", message);
        return "problem";
    }
}
