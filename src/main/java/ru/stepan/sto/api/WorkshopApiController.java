package ru.stepan.sto.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.stepan.sto.model.OrderStatus;
import ru.stepan.sto.repository.CatalogServiceRepository;
import ru.stepan.sto.repository.ServiceOrderRepository;
import ru.stepan.sto.service.AccountService;

@RestController
@Tag(name = "Автосервис")
public class WorkshopApiController {
    private final CatalogServiceRepository catalog;
    private final ServiceOrderRepository orders;
    private final AccountService accounts;

    public WorkshopApiController(CatalogServiceRepository catalog, ServiceOrderRepository orders, AccountService accounts) {
        this.catalog = catalog;
        this.orders = orders;
        this.accounts = accounts;
    }

    @GetMapping("/api/catalog")
    @Operation(summary = "Поиск услуг", description = "Войдите на сайт под любой ролью перед выполнением запроса.")
    public List<CatalogEntry> catalog(@RequestParam(defaultValue = "") String q) {
        String query = q.strip();
        return catalog.findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(query, query, Sort.by("name"))
                .stream().map(item -> new CatalogEntry(item.id, item.name, item.description, item.price)).toList();
    }

    @GetMapping("/api/my/orders")
    @Operation(summary = "Мои заявки", description = "Требуется вход под клиентом. Возвращаются только его заявки.")
    public List<OrderEntry> myOrders(Principal principal) {
        Long clientId = accounts.current(principal.getName()).id;
        return orders.findByClientId(clientId, Sort.by(Sort.Order.desc("createdAt"))).stream()
                .map(order -> new OrderEntry(order.id, order.car.plate, order.requestedService.name,
                        order.desiredDate, order.status, order.totalPrice)).toList();
    }

    public record CatalogEntry(Long id, String name, String description, BigDecimal price) {
    }

    public record OrderEntry(Long id, String plate, String service, LocalDate desiredDate,
                             OrderStatus status, BigDecimal totalPrice) {
    }
}
