package com.finance.manager.exception.user;

import com.finance.manager.exception.ErrorCategory;
import com.finance.manager.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum UserErrorCode implements ErrorCode {
    EMAIL_ALREADY_IN_USE(ErrorCategory.CONFLICT, "email.already_in_use");

    private final ErrorCategory category;
    private final String code;

}
