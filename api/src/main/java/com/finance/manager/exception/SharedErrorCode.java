package com.finance.manager.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SharedErrorCode implements ErrorCode{
    EMAIL_INVALID(ErrorCategory.VALIDATION, "email.invalid");

    private final ErrorCategory category;
    private final String code;
}
