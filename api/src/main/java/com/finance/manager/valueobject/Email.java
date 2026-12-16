package com.finance.manager.valueobject;

import com.finance.manager.exception.SharedErrorCode;
import com.finance.manager.exception.DomainException;
import java.util.Locale;
import java.util.regex.Pattern;

public record Email(String value) {

    private static final int MAX_LENGTH = 254;
    private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s.]+(\\.[^@\\s.]+)+$");

    public Email {
        if (value == null || value.isBlank()) {
            throw new DomainException(SharedErrorCode.EMAIL_INVALID, "E-mail não pode estar vazio");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > MAX_LENGTH) {
            throw new DomainException(SharedErrorCode.EMAIL_INVALID, "E-mail deve ter no máximo " + MAX_LENGTH + " caracteres");
        }
        if (!FORMAT.matcher(normalized).matches()) {
            throw new DomainException(SharedErrorCode.EMAIL_INVALID, "E-mail mal formatado");
        }
        value = normalized;
    }
}