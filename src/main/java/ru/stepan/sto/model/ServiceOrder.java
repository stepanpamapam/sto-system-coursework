package ru.stepan.sto.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
@Entity
@Table(name = "service_orders")
public class ServiceOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false)
    public User client;

    @ManyToOne(optional = false)
    public Car car;

    @ManyToOne(optional = false)
    public CatalogService requestedService;

    @ManyToMany
    @JoinTable(name = "order_services")
    public List<CatalogService> completedServices = new ArrayList<>();

    @Column(nullable = false)
    public LocalDate desiredDate;

    public LocalDate serviceDate;

    @Column(nullable = false)
    public LocalDateTime createdAt;

    public LocalDateTime startedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public OrderStatus status;

    @Column(length = 1000)
    public String comment;

    @Column(length = 1000)
    public String result;

    @Column(precision = 12, scale = 2)
    public BigDecimal totalPrice;

    @Version
    public Long version;
}
