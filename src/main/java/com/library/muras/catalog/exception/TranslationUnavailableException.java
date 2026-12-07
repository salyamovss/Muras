package com.library.muras.catalog.exception;

import lombok.Getter;

// reason уходит в ответ, чтобы админ видел, что не так: нет ключа, API не включён и т.п.
@Getter
public class TranslationUnavailableException extends RuntimeException {

    public enum Reason { NOT_CONFIGURED, REJECTED, UNAVAILABLE, UNSUPPORTED_LANGUAGE }

    private final Reason reason;

    public TranslationUnavailableException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public TranslationUnavailableException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }
}
