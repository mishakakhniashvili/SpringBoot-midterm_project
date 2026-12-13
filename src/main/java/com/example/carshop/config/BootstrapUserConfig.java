package com.example.carshop.config;

import com.example.carshop.entity.ShopUser;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;

@Configuration(proxyBeanMethods = false)
public class BootstrapUserConfig {
    @Bean
    ApplicationRunner bootstrapUser(EntityManager entityManager,
                                    PlatformTransactionManager transactions, PasswordEncoder encoder,
                                    @Value("${app.bootstrap.username:editor}") String username,
                                    @Value("${app.bootstrap.password:}") String password) {
        return args -> {
            if (password.isEmpty()) {
                return;
            }
            if (!username.matches("[A-Za-z0-9_.-]{1,80}")) {
                throw new IllegalArgumentException("Bootstrap username must be 1–80 letters, digits, dots, underscores or hyphens");
            }
            if (password.isBlank() || password.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalArgumentException("Bootstrap password must be non-blank and at most 72 UTF-8 bytes");
            }
            new TransactionTemplate(transactions).executeWithoutResult(status -> {
                if (entityManager.find(ShopUser.class, username) == null) {
                    entityManager.persist(new ShopUser(username, encoder.encode(password)));
                }
            });
        };
    }
}
