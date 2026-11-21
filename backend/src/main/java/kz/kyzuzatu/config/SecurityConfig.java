package kz.kyzuzatu.config;

import jakarta.servlet.http.HttpServletResponse;
import kz.kyzuzatu.repo.UserRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Доступ к API по ролям: client / manager / owner */
@Configuration
public class SecurityConfig {
    private static final String[] STAFF = {"MANAGER", "OWNER"};

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Только когда запущен сайт (в командах user/reset веб-сервера нет) */
    @Bean
    @ConditionalOnWebApplication
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwt, UserRepository users) throws Exception {
        http
            .csrf(c -> c.disable())                 // токен в заголовке, cookie-сессий нет
            .httpBasic(b -> b.disable())
            .formLogin(f -> f.disable())
            .logout(l -> l.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) -> json(res, 401, "Нужно войти в аккаунт"))
                .accessDeniedHandler((req, res, ex) -> json(res, 403, "Недостаточно прав")))
            .authorizeHttpRequests(a -> a
                // открыто всем
                .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/health", "/api/items", "/api/items/**", "/api/orders/busy").permitAll()
                // владелец
                .requestMatchers("/api/users/*/role").hasRole("OWNER")
                // сотрудники
                .requestMatchers("/api/users", "/api/users/**", "/api/payments", "/api/payments/**").hasAnyRole(STAFF)
                .requestMatchers("/api/items", "/api/items/**").hasAnyRole(STAFF)
                .requestMatchers(HttpMethod.PATCH, "/api/orders/**").hasAnyRole(STAFF)
                // остальное API — после входа
                .requestMatchers("/api/**").authenticated()
                // сайт, фото, статика
                .anyRequest().permitAll())
            .addFilterBefore(new JwtFilter(jwt, users), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private static void json(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}
