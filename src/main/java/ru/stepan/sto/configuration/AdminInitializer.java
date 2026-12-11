package ru.stepan.sto.configuration;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import ru.stepan.sto.model.Role;
import ru.stepan.sto.service.AccountService;

@Component
public class AdminInitializer implements ApplicationRunner {
    private final Environment environment;
    private final AccountService accounts;

    public AdminInitializer(Environment environment, AccountService accounts) {
        this.environment = environment;
        this.accounts = accounts;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        String email = environment.getProperty("STO_ADMIN_EMAIL");
        String password = environment.getProperty("STO_ADMIN_PASSWORD");
        if (email != null && accounts.countAdmins() == 0) {
            accounts.register("Администратор СТО", email, password, Role.ADMIN);
        }
    }
}
