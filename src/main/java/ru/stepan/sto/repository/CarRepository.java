package ru.stepan.sto.repository;

import ru.stepan.sto.model.*;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface CarRepository extends JpaRepository<Car, Long> {
    @EntityGraph(attributePaths = "owner")
    List<Car> findByOwnerId(Long ownerId, Sort sort);

    @Override
    @EntityGraph(attributePaths = "owner")
    List<Car> findAll(Sort sort);
}
