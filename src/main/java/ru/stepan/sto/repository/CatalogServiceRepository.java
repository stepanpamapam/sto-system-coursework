package ru.stepan.sto.repository;

import ru.stepan.sto.model.*;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface CatalogServiceRepository extends JpaRepository<CatalogService, Long> {
    List<CatalogService> findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(String name, String description, Sort sort);
}
