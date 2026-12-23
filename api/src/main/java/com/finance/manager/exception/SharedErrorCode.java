package com.finance.manager.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SharedErrorCode implements ErrorCode{
    EMAIL_INVALID(ErrorCategory.VALIDATION, "email.invalid"),
    NAME_INVALID(ErrorCategory.VALIDATION, "name.invalid"),
    PASSWORD_TOO_SHORT(ErrorCategory.VALIDATION, "password.too_short"),
    PASSWORD_TOO_LONG(ErrorCategory.VALIDATION, "password.too_long"),
    PASSWORD_CONTAINS_WHITESPACE(ErrorCategory.VALIDATION, "password.contains_whitespace");

    private final ErrorCategory category;
    private final String code;
}
