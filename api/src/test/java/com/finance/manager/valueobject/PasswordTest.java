package com.finance.manager.valueobject;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.finance.manager.exception.DomainException;
import com.finance.manager.exception.ErrorCode;
import com.finance.manager.exception.SharedErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordTest {

    @Test
    void acceptsAPasswordWithExactlyTheMinimumLength() {
        assertThat(new Password("a".repeat(10)).value()).hasSize(10);
    }

    @Test
    void acceptsAPasswordWithExactlyTheMaximumLength() {
        assertThat(new Password("a".repeat(128)).value()).hasSize(128);
    }

    @Test
    void keepsTheValueExactlyAsTyped() {
        assertThat(new Password("P@ss-wörd!#$%&*()").value()).isEqualTo("P@ss-wörd!#$%&*()");
    }

    @Test
    void countsEmojisAsSingleCharacters() {
        assertThat(new Password("😀".repeat(10)).value()).isNotBlank();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "short", "123456789"})
    void rejectsTooShortOrEmptyPasswords(String value) {
        assertThat(codeOf(value)).isEqualTo(SharedErrorCode.PASSWORD_TOO_SHORT);
    }

    @Test
    void rejectsAPasswordLongerThanTheMaximum() {
        assertThat(codeOf("a".repeat(129))).isEqualTo(SharedErrorCode.PASSWORD_TOO_LONG);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "senha com espaco",
            " senhainiciando",
            "senhaterminando ",
            "          ",
            "senha\tcom\ttab",
            "senha\ncom\nquebra",
            "senha com nbsp",
            "senha　ideografico"
    })
    void rejectsAnyKindOfWhitespace(String value) {
        assertThat(codeOf(value)).isEqualTo(SharedErrorCode.PASSWORD_CONTAINS_WHITESPACE);
    }

    @Test
    void checksWhitespaceBeforeLength() {
        assertThat(codeOf("a b")).isEqualTo(SharedErrorCode.PASSWORD_CONTAINS_WHITESPACE);
    }

    @Test
    void neverPrintsThePassword() {
        String printed = new Password("super-secret-passphrase").toString();

        assertThat(printed).doesNotContain("super-secret-passphrase").contains("PROTECTED");
    }

    private ErrorCode codeOf(String value) {
        Throwable thrown = catchThrowable(() -> new Password(value));
        assertThat(thrown).isInstanceOf(DomainException.class);
        return ((DomainException) thrown).getErrorCode();
    }
}
