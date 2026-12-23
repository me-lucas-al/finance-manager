package com.finance.manager.valueobject;

import com.finance.manager.exception.DomainException;
import com.finance.manager.exception.SharedErrorCode;

public record Password(String value) {
    public static final int MIN_LENGTH = 10;
    public static final int MAX_LENGTH = 128;

    public Password {
        if (value == null || value.isEmpty()) {
            throw new DomainException(SharedErrorCode.PASSWORD_TOO_SHORT, "must not be empty");
        }
        if (containsWhitespace(value)) {
            throw new DomainException(SharedErrorCode.PASSWORD_CONTAINS_WHITESPACE, "must not contain whitespace");
        }
        int length = value.codePointCount(0, value.length());
        if (length < MIN_LENGTH) {
            throw new DomainException(SharedErrorCode.PASSWORD_TOO_SHORT, "must have at least " + MIN_LENGTH + " characters");
        }
        if (length > MAX_LENGTH) {
            throw new DomainException(SharedErrorCode.PASSWORD_TOO_LONG, "must have at most " + MAX_LENGTH + " characters");
        }
    }

    private static boolean containsWhitespace(String value) {
        return value.codePoints().anyMatch(codePoint -> Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint));
    }

    @Override
    public String toString() {
        return "Password [PROTECTED]";
    }
}
