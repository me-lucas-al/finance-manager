package com.finance.manager.valueobject;

import com.finance.manager.exception.DomainException;
import com.finance.manager.exception.SharedErrorCode;

public record PersonName(String value) {
    public static final int MAX_LENGTH = 120;

    public PersonName {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()
                || trimmed.codePointCount(0, trimmed.length()) > MAX_LENGTH
                || trimmed.chars().anyMatch(Character::isISOControl)) {
            throw new DomainException(SharedErrorCode.NAME_INVALID);
        }
        value = trimmed;
    }
}
