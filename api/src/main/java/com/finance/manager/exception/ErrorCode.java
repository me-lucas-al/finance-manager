package com.finance.manager.exception;

public interface ErrorCode {
    ErrorCategory getCategory();
    String getCode();
}
