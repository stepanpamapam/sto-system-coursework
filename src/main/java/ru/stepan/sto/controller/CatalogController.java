package ru.stepan.sto.controller;

import java.math.BigDecimal;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.stepan.sto.repository.CatalogServiceRepository;
import ru.stepan.sto.service.WorkshopService;

@Controller
public class CatalogController {
    private final CatalogServiceRepository catalog;
    private final WorkshopService workshop;

    public CatalogController(CatalogServiceRepository catalog, WorkshopService workshop) {
        this.catalog = catalog;
        this.workshop = workshop;
    }

    @GetMapping("/catalog")
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "name") String sort, Model model) {
        Sort order = switch (sort) {
            case "price" -> Sort.by("price", "name");
            case "priceDesc" -> Sort.by(Sort.Order.desc("price"), Sort.Order.asc("name"));
            default -> Sort.by("name");
        };
        model.addAttribute("items", catalog.findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(q.strip(), q.strip(), order));
        model.addAttribute("q", q);
        model.addAttribute("sort", sort);
        return "catalog";
    }

    @GetMapping("/admin/catalog/edit")
    public String edit(@RequestParam(required = false) Long id, Model model) {
        model.addAttribute("item", id == null ? null : workshop.catalogItem(id));
        return "catalog-edit";
    }

    @PostMapping("/admin/catalog/save")
    public String save(@RequestParam(required = false) Long id, @RequestParam String name,
                       @RequestParam String description, @RequestParam BigDecimal price) {
        workshop.saveCatalogItem(id, name, description, price);
        return "redirect:/catalog";
    }

    @PostMapping("/admin/catalog/delete")
    public String delete(@RequestParam Long id) {
        catalog.delete(workshop.catalogItem(id));
        return "redirect:/catalog";
    }
}
