package ru.stepan.sto.controller;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.stepan.sto.model.*;
import ru.stepan.sto.repository.*;
import ru.stepan.sto.service.*;

@Controller
public class OrderController {
    private final ServiceOrderRepository orders;
    private final CarRepository cars;
    private final CatalogServiceRepository catalog;
    private final AccountService accounts;
    private final WorkshopService workshop;

    public OrderController(ServiceOrderRepository orders, CarRepository cars, CatalogServiceRepository catalog,
                           AccountService accounts, WorkshopService workshop) {
        this.orders = orders;
        this.cars = cars;
        this.catalog = catalog;
        this.accounts = accounts;
        this.workshop = workshop;
    }

    @GetMapping({"/my/orders", "/staff/orders"})
    public String list(Principal principal, HttpServletRequest request, @RequestParam(defaultValue = "") String q,
                       @RequestParam(required = false) OrderStatus status, @RequestParam(defaultValue = "date") String sort,
                       Model model) {
        boolean mine = request.getRequestURI().startsWith(request.getContextPath() + "/my/");
        Sort order = switch (sort) {
            case "car" -> Sort.by("car.plate");
            case "client" -> Sort.by("client.fullName");
            case "status" -> Sort.by("status");
            default -> Sort.by(Sort.Order.desc("createdAt"));
        };
        List<ServiceOrder> result = mine ? orders.findByClientId(accounts.current(principal.getName()).id, order)
                : orders.findAll(order);
        String query = q.strip().toLowerCase(Locale.ROOT);
        result.removeIf(row -> (status != null && row.status != status)
                || !(row.desiredDate + " " + row.createdAt.toLocalDate() + " " + row.car.plate + " " + row.car.make + " "
                + row.client.fullName + " " + row.client.email + " " + row.requestedService.name + " " + row.status.label)
                .toLowerCase(Locale.ROOT).contains(query));
        model.addAttribute("orders", result);
        model.addAttribute("mine", mine);
        model.addAttribute("path", mine ? "/my/orders" : "/staff/orders");
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("status", status);
        model.addAttribute("sort", sort);
        model.addAttribute("q", q);
        return "orders";
    }

    @GetMapping("/my/orders/new")
    public String create(Principal principal, Model model) {
        model.addAttribute("cars", cars.findByOwnerId(accounts.current(principal.getName()).id, Sort.by("plate")));
        model.addAttribute("items", catalog.findAll(Sort.by("name")));
        LocalDate today = LocalDate.now();
        model.addAttribute("today", today);
        model.addAttribute("latestBookingDate", Input.latestBookingDate(today));
        return "order-new";
    }

    @PostMapping("/my/orders/new")
    public String create(Principal principal, @RequestParam Long carId, @RequestParam Long serviceId,
                         @RequestParam LocalDate date, @RequestParam String comment) {
        workshop.createOrder(accounts.current(principal.getName()), carId, serviceId, date, comment);
        return "redirect:/my/orders";
    }

    @GetMapping("/staff/orders/edit")
    public String edit(@RequestParam Long id, Model model) {
        ServiceOrder order = workshop.order(id);
        List<OrderStatus> next = switch (order.status) {
            case NEW -> List.of(OrderStatus.IN_PROGRESS, OrderStatus.CANCELLED);
            case IN_PROGRESS -> List.of(OrderStatus.IN_PROGRESS, OrderStatus.COMPLETED, OrderStatus.CANCELLED);
            case COMPLETED, CANCELLED -> List.of();
        };
        model.addAttribute("order", order);
        model.addAttribute("next", next);
        model.addAttribute("items", catalog.findAll(Sort.by("name")));
        model.addAttribute("latestBookingDate", Input.latestBookingDate(LocalDate.now()));
        model.addAttribute("selected", order.completedServices.stream().map(item -> item.id).toList());
        return "order-edit";
    }

    @PostMapping("/staff/orders/edit")
    public String edit(@RequestParam Long id, @RequestParam Long version, @RequestParam OrderStatus status,
                       @RequestParam(required = false) LocalDate serviceDate,
                       @RequestParam(required = false) List<Long> completed,
                       @RequestParam(required = false) BigDecimal total, @RequestParam String result) {
        workshop.serviceOrder(id, version, status, serviceDate, completed, total, result);
        return "redirect:/staff/orders";
    }
}
