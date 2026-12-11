package com.coworkhub.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.ZoneOffset;

@Configuration
public class AppConfig {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.expiration-minutes}")
    private long jwtExpirationMinutes;

    /** Falla al arrancar si la configuración del JWT es insegura o inválida. */
    @PostConstruct
    void validateConfiguration() {
        if (jwtSecret == null || jwtSecret.length() < 32) {
            throw new IllegalStateException("app.jwt.secret debe tener al menos 32 caracteres");
        }
        if (jwtExpirationMinutes <= 0) {
            throw new IllegalStateException("app.jwt.expiration-minutes debe ser mayor que 0");
        }
    }

    /** Reloj de negocio (zona horaria del sistema). Se inyecta para poder fijar la hora en las pruebas. */
    @Bean
    @Primary
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    /** Reloj UTC para los instantes del token JWT. */
    @Bean("utcClock")
    public Clock utcClock() {
        return Clock.system(ZoneOffset.UTC);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
