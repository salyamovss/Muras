package com.library.muras.catalog.exception;

import java.util.Map;

public class ConflictException extends ApiException {
    public ConflictException(String message) {
        this(ErrorCode.CONFLICT, message);
    }

    public ConflictException(ErrorCode code, String message) {
        this(code, message, Map.of());
    }

    public ConflictException(ErrorCode code, String message, Map<String, Object> params) {
        super(code, message, params);
    }
}
