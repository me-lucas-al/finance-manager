package com.finance.manager.valueobject;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.finance.manager.exception.DomainException;
import com.finance.manager.exception.SharedErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class EmailTest {

    @Test
    void trimsAndLowercasesTheValue() {
        assertThat(new Email("  Ana@Example.COM ").value()).isEqualTo("ana@example.com");
    }

    @Test
    void treatsEmailsWithDifferentCaseAsEqual() {
        assertThat(new Email("ANA@example.com")).isEqualTo(new Email("ana@example.com"));
    }

    @Test
    void acceptsAnAddressWithSubdomainsAndPlusTag() {
        assertThat(new Email("ana+tag@mail.example.com.br").value()).isEqualTo("ana+tag@mail.example.com.br");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "ana", "ana@", "@example.com", "ana@example", "an a@example.com",
            "a@@example.com", "ana@example..com", "ana@.example.com", "ana@example.com."})
    void rejectsInvalidValues(String value) {
        assertThatThrownBy(() -> new Email(value))
                .isInstanceOfSatisfying(DomainException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(SharedErrorCode.EMAIL_INVALID));
    }

    @Test
    void acceptsAnAddressWithExactlyTheMaximumLength() {
        String local = "a".repeat(254 - "@example.com".length());

        assertThat(new Email(local + "@example.com").value()).hasSize(254);
    }

    @Test
    void rejectsAValueLongerThanTheMaximumLength() {
        String tooLong = "a".repeat(255 - "@example.com".length() + 1) + "@example.com";

        assertThatThrownBy(() -> new Email(tooLong))
                .isInstanceOfSatisfying(DomainException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(SharedErrorCode.EMAIL_INVALID));
    }

    @Test
    void neverLeaksTheAddressInTheMessage() {
        assertThatThrownBy(() -> new Email("ana@"))
                .isInstanceOfSatisfying(DomainException.class, exception ->
                        assertThat(exception.getMessage()).doesNotContain("ana@"));
    }
}
