package com.library.muras.catalog.exception;

import lombok.Getter;

import java.util.Map;

@Getter
public abstract class ApiException extends RuntimeException {

    private final ErrorCode code;
    private final Map<String, Object> params;

    protected ApiException(ErrorCode code, String message, Map<String, Object> params) {
        super(message);
        this.code = code;
        this.params = params == null ? Map.of() : params;
    }
}
