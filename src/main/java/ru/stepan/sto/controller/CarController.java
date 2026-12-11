package ru.stepan.sto.controller;

import java.security.Principal;
import java.time.Year;
import java.util.List;
import java.util.Locale;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.stepan.sto.model.*;
import ru.stepan.sto.repository.*;
import ru.stepan.sto.service.*;

@Controller
public class CarController {
    private final CarRepository cars;
    private final UserRepository users;
    private final AccountService accounts;
    private final WorkshopService workshop;

    public CarController(CarRepository cars, UserRepository users, AccountService accounts, WorkshopService workshop) {
        this.cars = cars;
        this.users = users;
        this.accounts = accounts;
        this.workshop = workshop;
    }

    @GetMapping({"/my/cars", "/staff/cars"})
    public String list(Principal principal, HttpServletRequest request, @RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "plate") String sort, Model model) {
        boolean mine = request.getRequestURI().startsWith(request.getContextPath() + "/my/");
        Sort order = switch (sort) {
            case "make" -> Sort.by("make", "model");
            case "year" -> Sort.by(Sort.Order.desc("productionYear"));
            default -> Sort.by("plate");
        };
        List<Car> result = mine ? cars.findByOwnerId(accounts.current(principal.getName()).id, order) : cars.findAll(order);
        String query = q.strip().toLowerCase(Locale.ROOT);
        result.removeIf(car -> !(car.make + " " + car.model + " " + car.plate + " " + car.owner.fullName)
                .toLowerCase(Locale.ROOT).contains(query));
        model.addAttribute("cars", result);
        model.addAttribute("mine", mine);
        model.addAttribute("path", mine ? "/my/cars" : "/staff/cars");
        model.addAttribute("q", q);
        model.addAttribute("sort", sort);
        return "cars";
    }

    @GetMapping({"/my/cars/edit", "/admin/cars/edit"})
    public String edit(Principal principal, HttpServletRequest request, @RequestParam(required = false) Long id, Model model) {
        boolean admin = request.getRequestURI().startsWith(request.getContextPath() + "/admin/");
        Car car = id == null ? null : admin ? workshop.car(id) : workshop.ownCar(id, accounts.current(principal.getName()));
        model.addAttribute("car", car);
        model.addAttribute("admin", admin);
        model.addAttribute("owners", admin && id == null ? users.findAll(Sort.by("fullName")) : List.of());
        model.addAttribute("currentYear", Year.now().getValue());
        return "car-edit";
    }

    @PostMapping({"/my/cars/save", "/admin/cars/save"})
    public String save(Principal principal, HttpServletRequest request, @RequestParam(required = false) Long id,
                       @RequestParam(required = false) Long ownerId, @RequestParam String make,
                       @RequestParam String model, @RequestParam String plate, @RequestParam int year) {
        boolean admin = request.getRequestURI().startsWith(request.getContextPath() + "/admin/");
        User owner = admin && id == null ? accounts.find(ownerId) : accounts.current(principal.getName());
        workshop.saveCar(id, owner, admin, make, model, plate, year);
        return admin ? "redirect:/staff/cars" : "redirect:/my/cars";
    }

    @PostMapping({"/my/cars/delete", "/admin/cars/delete"})
    public String delete(Principal principal, HttpServletRequest request, @RequestParam Long id) {
        boolean admin = request.getRequestURI().startsWith(request.getContextPath() + "/admin/");
        workshop.deleteCar(id, accounts.current(principal.getName()), admin);
        return admin ? "redirect:/staff/cars" : "redirect:/my/cars";
    }
}
