package ru.stepan.sto.controller;

import java.security.Principal;
import java.time.Duration;
import java.util.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.stepan.sto.model.*;
import ru.stepan.sto.repository.*;
import ru.stepan.sto.service.AccountService;

@Controller
public class AdminController {
    private final UserRepository users;
    private final ServiceOrderRepository orders;
    private final AccountService accounts;

    public AdminController(UserRepository users, ServiceOrderRepository orders, AccountService accounts) {
        this.users = users;
        this.orders = orders;
        this.accounts = accounts;
    }

    @GetMapping({"/staff/users", "/admin/users"})
    public String users(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "fullName") String sort,
                        Principal principal, Model model) {
        Sort order = switch (sort) {
            case "email" -> Sort.by("email");
            case "role" -> Sort.by("role", "fullName");
            default -> Sort.by("fullName");
        };
        model.addAttribute("users", users.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(q.strip(), q.strip(), order));
        model.addAttribute("roles", Role.values());
        model.addAttribute("current", principal.getName());
        model.addAttribute("q", q);
        model.addAttribute("sort", sort);
        return "users";
    }

    @GetMapping("/admin/users/edit")
    public String edit(@RequestParam(required = false) Long id, Model model) {
        model.addAttribute("profile", id == null ? null : accounts.find(id));
        model.addAttribute("roles", Role.values());
        return "user-edit";
    }

    @PostMapping("/admin/users/save")
    public String save(@RequestParam(required = false) Long id, @RequestParam String fullName,
                       @RequestParam(required = false) String email, @RequestParam(required = false) String password,
                       @RequestParam(required = false) Role role, @RequestParam(required = false) String phone) {
        if (id == null) {
            accounts.register(fullName, email, password, role);
        } else {
            accounts.updateProfile(accounts.find(id), fullName, phone);
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/admin/users/role")
    public String changeRole(Principal principal, @RequestParam Long id, @RequestParam Role role) {
        accounts.changeRole(accounts.current(principal.getName()), id, role);
        return "redirect:/admin/users";
    }

    @PostMapping("/admin/users/delete")
    public String delete(Principal principal, @RequestParam Long id) {
        if (accounts.current(principal.getName()).id.equals(id)) {
            throw new IllegalArgumentException("Свою учётную запись удалить нельзя.");
        }
        users.delete(accounts.find(id));
        return "redirect:/admin/users";
    }

    @GetMapping("/admin/statistics")
    public String statistics(Model model) {
        Map<OrderStatus, Integer> counts = new EnumMap<>(OrderStatus.class);
        for (OrderStatus status : OrderStatus.values()) {
            counts.put(status, 0);
        }
        long seconds = 0;
        int started = 0;
        int total = 0;
        for (ServiceOrder order : orders.findAll()) {
            counts.put(order.status, counts.get(order.status) + 1);
            total++;
            if (order.startedAt != null) {
                seconds += Duration.between(order.createdAt, order.startedAt).toSeconds();
                started++;
            }
        }
        model.addAttribute("counts", counts);
        model.addAttribute("total", total);
        model.addAttribute("users", users.count());
        model.addAttribute("average", started == 0 ? null : seconds / (60.0 * started));
        return "statistics";
    }
}
