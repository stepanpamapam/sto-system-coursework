package ru.stepan.sto.configuration;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import ru.stepan.sto.repository.UserRepository;

@Configuration
public class SecurityConfiguration {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, UserRepository users) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/register", "/login", "/about", "/style.css", "/vendor/bootstrap/bootstrap.min.css", "/error", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/staff/**").hasAnyRole("EMPLOYEE", "ADMIN")
                        .requestMatchers("/my/**", "/api/my/**").hasRole("CLIENT")
                        .anyRequest().authenticated())
                .addFilterAfter(new OncePerRequestFilter() {
                    @Override
                    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                                    FilterChain chain) throws ServletException, IOException {
                        var authentication = SecurityContextHolder.getContext().getAuthentication();
                        if (authentication != null && !(authentication instanceof AnonymousAuthenticationToken)) {
                            var user = users.findByEmail(authentication.getName());
                            if (user.isEmpty() || authentication.getAuthorities().stream()
                                    .noneMatch(authority -> authority.getAuthority().equals("ROLE_" + user.get().role.name()))) {
                                new SecurityContextLogoutHandler().logout(request, response, authentication);
                                response.sendRedirect(request.getContextPath() + "/login");
                                return;
                            }
                        }
                        chain.doFilter(request, response);
                    }
                }, AnonymousAuthenticationFilter.class)
                .formLogin(login -> login.loginPage("/login").defaultSuccessUrl("/dashboard", true))
                .logout(logout -> logout.logoutSuccessUrl("/"))
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return email -> users.findByEmail(email.strip().toLowerCase(java.util.Locale.ROOT))
                .map(user -> User.withUsername(user.email)
                        .password(user.passwordHash).roles(user.role.name()).build())
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден"));
    }
}
