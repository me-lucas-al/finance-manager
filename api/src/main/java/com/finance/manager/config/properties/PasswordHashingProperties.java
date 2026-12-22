package com.finance.manager.config.properties;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.security.password-hashing")
public record PasswordHashingProperties(
        @Min(19_456) int memoryKib,
        @Min(2) int iterations,
        @Min(1) int parallelism) {
}