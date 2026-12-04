package com.library.muras.catalog.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorBody(int status, ErrorCode code, String message, Map<String, Object> params,
                        Map<String, String> fields) {

    public static ErrorBody of(int status, ErrorCode code, String message) {
        return new ErrorBody(status, code, message, null, null);
    }
}
