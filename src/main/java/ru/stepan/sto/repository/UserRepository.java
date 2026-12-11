package ru.stepan.sto.repository;

import ru.stepan.sto.model.*;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    List<User> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(String name, String email, Sort sort);
    long countByRole(Role role);
}
