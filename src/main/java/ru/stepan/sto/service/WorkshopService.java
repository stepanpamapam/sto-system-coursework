package ru.stepan.sto.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.stepan.sto.model.*;
import ru.stepan.sto.repository.*;

@Service
public class WorkshopService {
    private static final Logger log = LoggerFactory.getLogger(WorkshopService.class);

    private final CarRepository cars;
    private final CatalogServiceRepository catalog;
    private final ServiceOrderRepository orders;

    public WorkshopService(CarRepository cars, CatalogServiceRepository catalog, ServiceOrderRepository orders) {
        this.cars = cars;
        this.catalog = catalog;
        this.orders = orders;
    }

    public Car car(Long id) {
        return cars.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public CatalogService catalogItem(Long id) {
        return catalog.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public ServiceOrder order(Long id) {
        return orders.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public Car ownCar(Long id, User client) {
        Car car = car(id);
        if (!car.owner.id.equals(client.id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return car;
    }

    @Transactional
    public void saveCar(Long id, User owner, boolean administrator, String make, String model, String plate, int year) {
        Car car = new Car();
        if (id == null) {
            car.owner = owner;
        } else {
            car = administrator ? car(id) : ownCar(id, owner);
        }
        car.make = Input.name(make, 100, "Марка");
        car.model = Input.text(model, 100, "Модель");
        car.plate = Input.plate(plate);
        int currentYear = Year.now().getValue();
        if (year < 1886 || year > currentYear) {
            throw new IllegalArgumentException("Укажите год выпуска от 1886 до " + currentYear + ".");
        }
        car.productionYear = year;
        cars.saveAndFlush(car);
        log.info("Сохранён автомобиль id={} ownerId={}", car.id, car.owner.id);
    }

    @Transactional
    public void deleteCar(Long id, User client, boolean administrator) {
        cars.delete(administrator ? car(id) : ownCar(id, client));
        cars.flush();
        log.info("Удалён автомобиль id={} actorId={}", id, client.id);
    }

    @Transactional
    public void saveCatalogItem(Long id, String name, String description, BigDecimal price) {
        CatalogService item = id == null ? new CatalogService() : catalogItem(id);
        item.name = Input.text(name, 150, "Название");
        item.description = Input.text(description, 1000, "Описание");
        item.price = Input.money(price);
        catalog.saveAndFlush(item);
        log.info("Сохранена услуга id={}", item.id);
    }

    @Transactional
    public void createOrder(User client, Long carId, Long serviceId, LocalDate date, String comment) {
        LocalDate today = LocalDate.now();
        if (date == null || date.isBefore(today) || date.isAfter(Input.latestBookingDate(today))) {
            throw new IllegalArgumentException("Выберите желаемую дату в пределах ближайшего года, начиная с сегодняшнего дня.");
        }
        ServiceOrder order = new ServiceOrder();
        order.client = client;
        order.car = ownCar(carId, client);
        order.requestedService = catalogItem(serviceId);
        order.desiredDate = date;
        order.comment = Input.optional(comment, 1000, "Комментарий");
        order.createdAt = LocalDateTime.now();
        order.status = OrderStatus.NEW;
        orders.saveAndFlush(order);
        log.info("Создана заявка id={} clientId={} carId={}", order.id, client.id, carId);
    }

    @Transactional
    public void serviceOrder(Long id, Long version, OrderStatus next, LocalDate serviceDate,
                             List<Long> completedIds, BigDecimal total, String result) {
        ServiceOrder order = order(id);
        if (!order.version.equals(version)) {
            throw new IllegalArgumentException("Заявка была изменена. Откройте её заново.");
        }
        boolean allowed = switch (order.status) {
            case NEW -> next == OrderStatus.IN_PROGRESS || next == OrderStatus.CANCELLED;
            case IN_PROGRESS -> next != OrderStatus.NEW;
            case COMPLETED, CANCELLED -> false;
        };
        if (!allowed) {
            throw new IllegalArgumentException("Этот переход между статусами недоступен.");
        }
        if (next == OrderStatus.IN_PROGRESS && order.startedAt == null) {
            order.startedAt = LocalDateTime.now();
        }
        if (serviceDate != null && serviceDate.isBefore(order.createdAt.toLocalDate())) {
            throw new IllegalArgumentException("Дата обслуживания предшествует созданию заявки.");
        }
        if (serviceDate != null && serviceDate.isAfter(Input.latestBookingDate(LocalDate.now()))) {
            throw new IllegalArgumentException("Дату обслуживания можно назначить не более чем на год вперёд.");
        }
        if (next == OrderStatus.COMPLETED && (serviceDate == null || serviceDate.isAfter(LocalDate.now())
                || total == null || completedIds == null || completedIds.isEmpty())) {
            throw new IllegalArgumentException("Для завершения укажите фактическую дату, оказанные услуги и итоговую стоимость.");
        }
        OrderStatus previous = order.status;
        order.status = next;
        order.serviceDate = serviceDate;
        order.totalPrice = total == null ? null : Input.money(total);
        order.result = Input.optional(result, 1000, "Результат");
        order.completedServices.clear();
        if (completedIds != null) {
            for (Long serviceId : new LinkedHashSet<>(completedIds)) {
                order.completedServices.add(catalogItem(serviceId));
            }
        }
        orders.flush();
        log.info("Обновлена заявка id={} previous={} current={}", id, previous, next);
    }
}
