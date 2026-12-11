package ru.stepan.sto;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import ru.stepan.sto.model.Role;
import ru.stepan.sto.repository.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "STO_ADMIN_EMAIL=admin@sto.test",
        "STO_ADMIN_PASSWORD=AdminTest-123"
})
@AutoConfigureMockMvc
class StoSystemApplicationTests {
    private static final String SCHEMA = "sto_test_" + UUID.randomUUID().toString().replace("-", "");
    private static final String URL = System.getenv().getOrDefault("STO_DB_URL", "jdbc:postgresql://localhost:5432/sto_coursework");
    private static final String USER = System.getenv().getOrDefault("STO_DB_USER", "stepan");
    private static final String PASSWORD = System.getenv().getOrDefault("STO_DB_PASSWORD", "");
    private static final String CLIENT_PASSWORD = "ClientTest-123";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository users;
    @Autowired CatalogServiceRepository catalog;
    @Autowired CarRepository cars;
    @Autowired ServiceOrderRepository orders;

    @DynamicPropertySource
    static void useTestSchema(DynamicPropertyRegistry registry) throws SQLException {
        runSql("create schema " + SCHEMA);
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> SCHEMA);
        registry.add("spring.flyway.default-schema", () -> SCHEMA);
    }

    @AfterAll
    static void removeTestSchema() throws SQLException {
        runSql("drop schema if exists " + SCHEMA + " cascade");
    }

    private static void runSql(String sql) throws SQLException {
        try (var connection = DriverManager.getConnection(URL, USER, PASSWORD);
             var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    @Test
    void publishesSwaggerAndAppliesVersionedMigrations() throws Exception {
        assertEquals(2, jdbc.queryForObject("select count(*) from " + SCHEMA
                + ".flyway_schema_history where success and version in ('1', '2')", Integer.class));
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/catalog'].get").exists())
                .andExpect(jsonPath("$.paths['/api/my/orders'].get").exists());
        mvc.perform(get("/api/catalog")).andExpect(status().is3xxRedirection());
    }

    @Test
    void completesOrderWithThreeRealSessions() throws Exception {
        MockHttpSession admin = login("admin@sto.test", "AdminTest-123");
        mvc.perform(get("/admin/statistics").session(admin)).andExpect(content().string(containsString("Пока нет данных")));
        mvc.perform(get("/admin/catalog/edit").session(admin)).andExpect(status().isOk());
        mvc.perform(post("/admin/catalog/save").with(csrf()).session(admin)
                        .param("name", "Диагностика").param("description", "Осмотр").param("price", "1500.00"))
                .andExpect(redirectedUrl("/catalog"));
        String serviceId = catalog.findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                "Диагностика", "Диагностика", Sort.unsorted()).getFirst().id.toString();
        mvc.perform(get("/admin/catalog/edit").session(admin).param("id", serviceId)).andExpect(status().isOk());
        mvc.perform(get("/api/catalog").session(admin).param("q", "Диагностика"))
                .andExpect(jsonPath("$[0].name").value("Диагностика"));
        mvc.perform(get("/api/my/orders").session(admin)).andExpect(status().isForbidden());
        mvc.perform(get("/catalog").session(admin).param("sort", "priceDesc").param("q", "Осмотр"))
                .andExpect(content().string(containsString("Диагностика")));
        mvc.perform(post("/admin/users/save").with(csrf()).session(admin)
                        .param("fullName", "Мастер").param("email", "staff@sto.test")
                        .param("password", CLIENT_PASSWORD).param("role", "EMPLOYEE"))
                .andExpect(redirectedUrl("/admin/users"));

        register("owner@sto.test", "Владелец");
        var account = users.findByEmail("owner@sto.test").orElseThrow();
        assertEquals(Role.CLIENT, account.role);
        assertNotEquals(CLIENT_PASSWORD, account.passwordHash);
        MockHttpSession client = login("owner@sto.test", CLIENT_PASSWORD);
        mvc.perform(get("/dashboard").session(client)).andExpect(content().string(containsString("Мои автомобили")));
        mvc.perform(get("/my/cars/edit").session(client)).andExpect(status().isOk());
        mvc.perform(post("/my/cars/save").with(csrf()).session(client)
                        .param("make", "Лада").param("model", "Веста").param("plate", "А123АА").param("year", "2022"))
                .andExpect(redirectedUrl("/my/cars"));
        String carId = cars.findByOwnerId(account.id, Sort.unsorted()).getFirst().id.toString();
        mvc.perform(get("/my/cars").session(client).param("sort", "year").param("q", "Лада"))
                .andExpect(content().string(containsString("А123АА")));
        mvc.perform(post("/my/orders/new").with(csrf()).session(client).param("carId", carId)
                        .param("serviceId", serviceId).param("date", LocalDate.now().toString())
                        .param("comment", "<b>Отметка</b>"))
                .andExpect(redirectedUrl("/my/orders"));
        for (String date : new String[]{LocalDate.now().minusDays(1).toString(),
                LocalDate.now().plusYears(2).toString(), "2026-02-30"}) {
            mvc.perform(post("/my/orders/new").with(csrf()).session(client).param("carId", carId)
                            .param("serviceId", serviceId).param("date", date).param("comment", ""))
                    .andExpect(status().isBadRequest());
        }
        assertEquals(1, orders.findByClientId(account.id, Sort.unsorted()).size());
        var order = orders.findByClientId(account.id, Sort.unsorted()).getFirst();
        String id = order.id.toString();
        mvc.perform(post("/my/cars/delete").with(csrf()).session(client).param("id", carId))
                .andExpect(status().isConflict());

        register("other@sto.test", "Другой");
        MockHttpSession other = login("other@sto.test", CLIENT_PASSWORD);
        mvc.perform(get("/my/orders").session(other)).andExpect(content().string(not(containsString("А123АА"))));
        mvc.perform(get("/api/my/orders").session(other)).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get("/api/my/orders").session(client)).andExpect(jsonPath("$[0].plate").value("А123АА"));
        mvc.perform(get("/my/cars/edit").session(other).param("id", carId)).andExpect(status().isForbidden());

        MockHttpSession staff = login("staff@sto.test", CLIENT_PASSWORD);
        mvc.perform(get("/staff/orders").session(staff).param("status", "NEW").param("sort", "car"))
                .andExpect(content().string(containsString("А123АА")));
        mvc.perform(get("/staff/orders/edit").session(staff).param("id", id))
                .andExpect(content().string(containsString("&lt;b&gt;Отметка&lt;/b&gt;")));
        changeOrder(staff, id, order.version.toString(), "IN_PROGRESS").andExpect(redirectedUrl("/staff/orders"));
        changeOrder(staff, id, order.version.toString(), "CANCELLED").andExpect(status().isBadRequest());
        var working = orders.findById(order.id).orElseThrow();
        assertNotNull(working.startedAt);
        mvc.perform(post("/staff/orders/edit").with(csrf()).session(staff).param("id", id)
                        .param("version", working.version.toString()).param("status", "COMPLETED")
                        .param("serviceDate", LocalDate.now().toString()).param("completed", serviceId)
                        .param("total", "1500.00").param("result", "Готово"))
                .andExpect(redirectedUrl("/staff/orders"));
        mvc.perform(get("/my/orders").session(client)).andExpect(content().string(containsString("Готово")));
        mvc.perform(get("/admin/statistics").session(admin))
                .andExpect(content().string(containsString("мин.")))
                .andExpect(content().string(containsString("<meter")));
        mvc.perform(get("/admin/users").session(admin).param("sort", "role"))
                .andExpect(content().string(containsString("Мастер")));
        String staffId = users.findByEmail("staff@sto.test").orElseThrow().id.toString();
        mvc.perform(post("/admin/users/role").session(admin).with(csrf()).param("id", staffId).param("role", "CLIENT"))
                .andExpect(redirectedUrl("/admin/users"));
        mvc.perform(get("/staff/orders").session(staff)).andExpect(redirectedUrl("/login"));
    }

    @Test
    void validatesFormsAndProtectsAdministrativeActions() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/about")).andExpect(content().string(containsString("Кузнецов")));
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/register")).andExpect(status().isOk());
        mvc.perform(post("/register").with(csrf()).param("fullName", "Проверка").param("email", "wrong")
                        .param("password", CLIENT_PASSWORD))
                .andExpect(content().string(containsString("корректный email")));

        register("profile@sto.test", "Профиль");
        MockHttpSession client = login("profile@sto.test", CLIENT_PASSWORD);
        mvc.perform(get("/admin/statistics").session(client)).andExpect(status().isForbidden());
        mvc.perform(post("/profile").session(client).param("fullName", "Имя").param("phone", "1"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/profile").with(csrf()).session(client).param("fullName", "Новое имя").param("phone", "+7 (900) 123-45-67"))
                .andExpect(redirectedUrl("/profile?saved"));
        mvc.perform(get("/profile").session(client)).andExpect(content().string(containsString("Новое имя")));
        mvc.perform(post("/profile").with(csrf()).session(client).param("fullName", "Новое имя").param("phone", "abc"))
                .andExpect(status().isBadRequest()).andExpect(content().string(containsString("7–15 цифр")));
        mvc.perform(post("/profile").with(csrf()).session(client).param("fullName", "123").param("phone", ""))
                .andExpect(status().isBadRequest()).andExpect(content().string(containsString("должно содержать буквы")));
        for (String year : new String[]{"0001", "1800", String.valueOf(java.time.Year.now().getValue() + 1)}) {
            mvc.perform(post("/my/cars/save").with(csrf()).session(client).param("make", "Лада")
                            .param("model", "Веста").param("plate", "Т123ТТ").param("year", year))
                    .andExpect(status().isBadRequest()).andExpect(content().string(containsString("Укажите год выпуска")));
        }
        mvc.perform(post("/my/cars/save").with(csrf()).session(client).param("make", "Лада")
                        .param("model", "Веста").param("plate", "000000").param("year", "2022"))
                .andExpect(status().isBadRequest()).andExpect(content().string(containsString("Проверьте госномер")));
        assertTrue(cars.findByOwnerId(users.findByEmail("profile@sto.test").orElseThrow().id, Sort.unsorted()).isEmpty());
        mvc.perform(get("/my/orders/new").session(client)).andExpect(status().isOk());
        mvc.perform(get("/my/cars/edit").session(client).param("id", "999999")).andExpect(status().isNotFound());
        mvc.perform(post("/my/orders/new").with(csrf()).session(client).param("carId", "abc"))
                .andExpect(status().isBadRequest());

        MockHttpSession admin = login("admin@sto.test", "AdminTest-123");
        String accountId = users.findByEmail("profile@sto.test").orElseThrow().id.toString();
        mvc.perform(get("/admin/users/edit").session(admin).param("id", accountId)).andExpect(status().isOk());
        mvc.perform(post("/admin/users/save").with(csrf()).session(admin).param("id", accountId)
                        .param("fullName", "Имя клиента").param("phone", "89001234567"))
                .andExpect(redirectedUrl("/admin/users"));
        mvc.perform(get("/staff/cars").session(admin).param("sort", "make")).andExpect(status().isOk());
        mvc.perform(get("/admin/cars/edit").session(admin)).andExpect(status().isOk());
        mvc.perform(post("/admin/users/delete").with(csrf()).session(admin).param("id", accountId))
                .andExpect(redirectedUrl("/admin/users"));
        assertTrue(users.findByEmail("profile@sto.test").isEmpty());
    }

    private ResultActions changeOrder(MockHttpSession staff, String id,
                                                                            String version, String next) throws Exception {
        return mvc.perform(post("/staff/orders/edit").with(csrf()).session(staff).param("id", id)
                .param("version", version).param("status", next).param("result", ""));
    }

    private void register(String email, String name) throws Exception {
        mvc.perform(post("/register").with(csrf()).param("fullName", name).param("email", email)
                        .param("password", CLIENT_PASSWORD).param("role", "ADMIN"))
                .andExpect(redirectedUrl("/login?registered"));
    }

    private MockHttpSession login(String email, String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").with(csrf()).param("username", email).param("password", password))
                .andExpect(redirectedUrl("/dashboard")).andReturn().getRequest().getSession(false);
    }
}
