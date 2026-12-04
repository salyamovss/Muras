package com.library.muras.catalog.exception;

import java.util.Map;

public class BadRequestException extends ApiException {
    public BadRequestException(String message) {
        this(ErrorCode.BAD_REQUEST, message);
    }

    public BadRequestException(ErrorCode code, String message) {
        this(code, message, Map.of());
    }

    public BadRequestException(ErrorCode code, String message, Map<String, Object> params) {
        super(code, message, params);
    }
}
