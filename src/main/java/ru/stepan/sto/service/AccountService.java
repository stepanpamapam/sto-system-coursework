package ru.stepan.sto.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.stepan.sto.model.*;
import ru.stepan.sto.repository.UserRepository;

@Service
public class AccountService {
    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AccountService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    public long countAdmins() {
        return users.countByRole(Role.ADMIN);
    }

    public User current(String email) {
        return users.findByEmail(email).orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
    }

    @Transactional
    public void register(String name, String email, String password, Role role) {
        User user = new User();
        user.fullName = Input.name(name, 255, "ФИО");
        user.email = Input.text(email, 255, "Email").toLowerCase(Locale.ROOT);
        if (!user.email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Укажите корректный email.");
        }
        if (password == null || password.isBlank() || password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Пароль должен содержать минимум 8 символов и занимать до 72 байт.");
        }
        if (users.findByEmail(user.email).isPresent()) {
            throw new IllegalArgumentException("Этот email уже зарегистрирован.");
        }
        user.passwordHash = encoder.encode(password);
        user.role = role;
        users.saveAndFlush(user);
        log.info("Создана учётная запись id={} role={}", user.id, role);
    }

    @Transactional
    public void updateProfile(User user, String name, String phone) {
        User record = find(user.id);
        record.fullName = Input.name(name, 255, "ФИО");
        record.phone = Input.phone(phone);
        log.info("Обновлён профиль id={}", record.id);
    }

    public User find(Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    public void changeRole(User admin, Long id, Role role) {
        if (admin.id.equals(id)) {
            throw new IllegalArgumentException("Свою роль изменить нельзя.");
        }
        User account = find(id);
        Role previous = account.role;
        account.role = role;
        log.info("Изменена роль пользователя id={} previous={} current={} adminId={}", id, previous, role, admin.id);
    }
}
