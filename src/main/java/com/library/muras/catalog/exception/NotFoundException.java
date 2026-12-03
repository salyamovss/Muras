package com.library.muras.catalog.exception;

import java.util.Map;

public class NotFoundException extends ApiException {
    public NotFoundException(String message) {
        this(ErrorCode.NOT_FOUND, message);
    }

    public NotFoundException(ErrorCode code, String message) {
        this(code, message, Map.of());
    }

    public NotFoundException(ErrorCode code, String message, Map<String, Object> params) {
        super(code, message, params);
    }
}
