package com.finance.manager.valueobject;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.finance.manager.exception.DomainException;
import com.finance.manager.exception.SharedErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class PersonNameTest {

    @Test
    void trimsTheValue() {
        assertThat(new PersonName("  Ana  ").value()).isEqualTo("Ana");
    }

    @Test
    void acceptsAccentsAndInternalSpaces() {
        assertThat(new PersonName("José da Silva").value()).isEqualTo("José da Silva");
    }

    @Test
    void trimsControlCharactersAtTheEdges() {
        assertThat(new PersonName("Ana\n").value()).isEqualTo("Ana");
    }

    @Test
    void acceptsExactlyTheMaximumLength() {
        assertThat(new PersonName("a".repeat(120)).value()).hasSize(120);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "Ana\nSilva", "Ana\tSilva", "Ana\u0000Silva"})
    void rejectsEmptyBlankOrControlCharacters(String value) {
        assertInvalid(value);
    }

    @Test
    void rejectsANameLongerThanTheMaximum() {
        assertInvalid("a".repeat(121));
    }

    private void assertInvalid(String value) {
        Throwable thrown = catchThrowable(() -> new PersonName(value));

        assertThat(thrown).isInstanceOf(DomainException.class);
        assertThat(((DomainException) thrown).getErrorCode()).isEqualTo(SharedErrorCode.NAME_INVALID);
    }
}
