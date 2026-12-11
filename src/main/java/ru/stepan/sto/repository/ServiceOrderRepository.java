package ru.stepan.sto.repository;

import ru.stepan.sto.model.*;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface ServiceOrderRepository extends JpaRepository<ServiceOrder, Long> {
    @EntityGraph(attributePaths = {"client", "car", "requestedService"})
    List<ServiceOrder> findByClientId(Long clientId, Sort sort);

    @Override
    @EntityGraph(attributePaths = {"client", "car", "requestedService"})
    List<ServiceOrder> findAll(Sort sort);

    @Override
    @EntityGraph(attributePaths = {"client", "car", "requestedService", "completedServices"})
    Optional<ServiceOrder> findById(Long id);
}
