package com.finance.manager.config;

import java.util.Map;

import com.finance.manager.config.properties.PasswordHashingProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class PasswordEncoderConfig {

    private static final String ARGON2_ID = "argon2@SpringSecurity_v5_8";
    private static final int SALT_LENGTH = 16;
    private static final int HASH_LENGTH = 32;

    @Bean
    public PasswordEncoder passwordEncoder(PasswordHashingProperties properties) {
        PasswordEncoder argon2 = new Argon2PasswordEncoder(
                SALT_LENGTH,
                HASH_LENGTH,
                properties.parallelism(),
                properties.memoryKib(),
                properties.iterations());

        return new DelegatingPasswordEncoder(ARGON2_ID, Map.of(ARGON2_ID, argon2));
    }
}