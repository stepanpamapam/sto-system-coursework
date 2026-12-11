package ru.stepan.sto.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity
@Table(name = "catalog_services")
public class CatalogService {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public String name;

    @Column(nullable = false, length = 1000)
    public String description;

    @Column(nullable = false, precision = 12, scale = 2)
    public BigDecimal price;
}
