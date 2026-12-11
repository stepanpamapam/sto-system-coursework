package ru.stepan.sto.controller;

import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.stepan.sto.model.User;
import ru.stepan.sto.service.AccountService;

@ControllerAdvice(annotations = Controller.class)
public class Navigation {
    private final AccountService accounts;

    public Navigation(AccountService accounts) {
        this.accounts = accounts;
    }

    @ModelAttribute
    public void navigation(Principal principal, Model model) {
        model.addAttribute("signedIn", principal != null);
        if (principal != null) {
            User user = accounts.current(principal.getName());
            model.addAttribute("viewerRole", user.role.name());
            model.addAttribute("viewerName", user.fullName);
        }
    }
}
