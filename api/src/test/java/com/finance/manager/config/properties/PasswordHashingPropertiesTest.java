package com.finance.manager.config.properties;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PasswordHashingPropertiesTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsTheOwaspMinimum() {
        assertThat(validator.validate(new PasswordHashingProperties(19_456, 2, 1))).isEmpty();
    }

    @Test
    void acceptsStrongerSettings() {
        assertThat(validator.validate(new PasswordHashingProperties(65_536, 3, 2))).isEmpty();
    }

    @Test
    void rejectsMemoryBelowTheMinimum() {
        Set<ConstraintViolation<PasswordHashingProperties>> violations =
                validator.validate(new PasswordHashingProperties(19_455, 2, 1));

        assertThat(violations).hasSize(1);
        assertThat(violations.iterator().next().getPropertyPath()).hasToString("memoryKib");
    }

    @Test
    void rejectsFewerThanTwoIterations() {
        Set<ConstraintViolation<PasswordHashingProperties>> violations =
                validator.validate(new PasswordHashingProperties(19_456, 1, 1));

        assertThat(violations).hasSize(1);
        assertThat(violations.iterator().next().getPropertyPath()).hasToString("iterations");
    }

    @Test
    void rejectsZeroParallelism() {
        Set<ConstraintViolation<PasswordHashingProperties>> violations =
                validator.validate(new PasswordHashingProperties(19_456, 2, 0));

        assertThat(violations).hasSize(1);
        assertThat(violations.iterator().next().getPropertyPath()).hasToString("parallelism");
    }

    @Test
    void reportsEveryInvalidFieldAtOnce() {
        assertThat(validator.validate(new PasswordHashingProperties(0, 0, 0))).hasSize(3);
    }
}
