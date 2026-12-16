package com.finance.manager.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.finance.manager.valueobject.Email;
import org.junit.jupiter.api.Test;

class EmailConverterTest {

    private final EmailConverter converter = new EmailConverter();

    @Test
    void convertsAnEmailToItsText() {
        assertThat(converter.convertToDatabaseColumn(new Email("Ana@Example.com"))).isEqualTo("ana@example.com");
    }

    @Test
    void convertsTextBackToAnEmail() {
        assertThat(converter.convertToEntityAttribute("ana@example.com")).isEqualTo(new Email("ana@example.com"));
    }

    @Test
    void keepsNullAsNullInBothDirections() {
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }
}
