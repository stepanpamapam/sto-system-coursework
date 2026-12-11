package ru.stepan.sto.controller;

import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.stepan.sto.dto.RegistrationForm;
import ru.stepan.sto.model.Role;
import ru.stepan.sto.service.AccountService;

@Controller
public class PageController {
    private final AccountService accounts;

    public PageController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/")
    public String home() { return "home"; }

    @GetMapping("/about")
    public String about() { return "about"; }

    @GetMapping("/login")
    public String login() { return "login"; }

    @GetMapping("/register")
    public String register() { return "register"; }

    @PostMapping("/register")
    public String register(@ModelAttribute RegistrationForm form, Model model) {
        try {
            accounts.register(form.fullName(), form.email(), form.password(), Role.CLIENT);
        } catch (IllegalArgumentException exception) {
            model.addAttribute("message", exception.getMessage());
            model.addAttribute("fullName", form.fullName());
            model.addAttribute("email", form.email());
            return "register";
        }
        return "redirect:/login?registered";
    }

    @GetMapping("/dashboard")
    public String dashboard() { return "dashboard"; }

    @GetMapping("/profile")
    public String profile(Principal principal, Model model) {
        model.addAttribute("profile", accounts.current(principal.getName()));
        return "profile";
    }

    @PostMapping("/profile")
    public String profile(Principal principal, @RequestParam String fullName, @RequestParam String phone) {
        accounts.updateProfile(accounts.current(principal.getName()), fullName, phone);
        return "redirect:/profile?saved";
    }
}
