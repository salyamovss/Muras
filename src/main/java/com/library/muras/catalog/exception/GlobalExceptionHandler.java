package com.library.muras.catalog.exception;

import com.library.muras.common.storage.StorageException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mail.MailException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorBody> handleApi(ApiException ex) {
        HttpStatus status = switch (ex) {
            case NotFoundException ignored -> HttpStatus.NOT_FOUND;
            case ConflictException ignored -> HttpStatus.CONFLICT;
            default -> HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status)
                .body(new ErrorBody(status.value(), ex.getCode(), ex.getMessage(), ex.getParams(), null));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorBody> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fields = ex.getBindingResult().getFieldErrors()
                .stream()
                .collect(Collectors.toMap(FieldError::getField,
                        GlobalExceptionHandler::fieldReason, (oldValue, newValue) -> oldValue, LinkedHashMap::new));
        return ResponseEntity.badRequest().body(new ErrorBody(400, ErrorCode.VALIDATION_FAILED,
                "Invalid fields: " + String.join(", ", fields.keySet()), null, fields));
    }

    // "Size:8:72", "NotBlank", "Email": the frontend builds a readable reason from it
    private static String fieldReason(FieldError error) {
        String rule = String.valueOf(error.getCode());
        Object[] args = error.getArguments();
        if (("Size".equals(rule) || "Length".equals(rule)) && args != null && args.length >= 3) {
            return rule + ":" + args[2] + ":" + args[1];
        }
        if (("Min".equals(rule) || "Max".equals(rule) || "DecimalMin".equals(rule) || "DecimalMax".equals(rule))
                && args != null && args.length >= 2) {
            return rule + ":" + args[args.length - 1];
        }
        return rule;
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ResponseEntity<ErrorBody> handleInvalidRefreshToken(InvalidRefreshTokenException ex) {
        return error(HttpStatus.UNAUTHORIZED, ErrorCode.SESSION_EXPIRED, ex.getMessage());
    }

    // кривой JSON, неверный enum, нет тела запроса -> 400 (раньше превращалось в 401 через /error)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorBody> handleUnreadableBody(HttpMessageNotReadableException ex) {
        log.warn("Unreadable request body: {}", ex.getMessage());
        return error(HttpStatus.BAD_REQUEST, ErrorCode.MALFORMED_REQUEST, "Malformed or missing request body");
    }

    // мусор вместо UUID в пути, неверное значение enum в параметре (?status=NOPE) -> 400
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorBody> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return error(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_PARAMETER,
                "Invalid value for parameter '" + ex.getName() + "': " + ex.getValue());
    }

    // Исключения безопасности, брошенные из сервисов (requireSuperAdmin и т.п.).
    // Нужны явно, иначе их перехватил бы общий обработчик ниже и превратил бы в 500.
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorBody> handleAccessDenied(AccessDeniedException ex) {
        return error(HttpStatus.FORBIDDEN, ErrorCode.ACCESS_DENIED, "Access denied");
    }

    @ExceptionHandler(MailException.class)
    public ResponseEntity<ErrorBody> handleMail(MailException ex) {
        log.error("Mail sending failed", ex);
        return error(HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.MAIL_FAILED, "Email could not be sent, try again later");
    }

    @ExceptionHandler(TranslationUnavailableException.class)
    public ResponseEntity<ErrorBody> handleTranslation(TranslationUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new ErrorBody(503,
                ErrorCode.TRANSLATION_UNAVAILABLE, ex.getMessage(), Map.of("reason", ex.getReason().name()), null));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorBody> handleAuthentication(AuthenticationException ex) {
        ErrorCode code = authErrorCode(ex);
        return error(HttpStatus.UNAUTHORIZED, code, authErrorMessage(code));
    }

    public static ErrorCode authErrorCode(AuthenticationException ex) {
        return switch (ex) {
            case BadCredentialsException ignored -> ErrorCode.BAD_CREDENTIALS;
            case LockedException ignored -> ErrorCode.ACCOUNT_LOCKED;
            case DisabledException ignored -> ErrorCode.ACCOUNT_DISABLED;
            default -> ErrorCode.UNAUTHORIZED;
        };
    }

    public static String authErrorMessage(ErrorCode code) {
        return switch (code) {
            case BAD_CREDENTIALS -> "Invalid username or password";
            case ACCOUNT_LOCKED -> "Account temporarily locked";
            case ACCOUNT_DISABLED -> "Account disabled";
            default -> "Authentication required or token invalid";
        };
    }

    @ExceptionHandler(RangeNotSatisfiableException.class)
    public ResponseEntity<Void> handleRangeNotSatisfiable(RangeNotSatisfiableException ex) {
        return ResponseEntity
                .status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                .header(HttpHeaders.CONTENT_RANGE, "bytes */" + ex.getTotalSize())
                .build();
    }

    @ExceptionHandler(StorageException.class)
    public ResponseEntity<ErrorBody> handleStorage(StorageException ex) {
        log.error("File storage error", ex);
        return error(HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.STORAGE_UNAVAILABLE, "File storage is unavailable");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorBody> handleConstraintViolation(ConstraintViolationException ex) {
        return error(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, ex.getMessage());
    }

    // ограничение базы сработало раньше проверок в сервисе: отвечаем 400/409, а не 500
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorBody> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
        String sqlState = sqlState(ex);
        if ("23505".equals(sqlState)) {
            return error(HttpStatus.CONFLICT, ErrorCode.DUPLICATE_RECORD, "Such a record already exists");
        }
        if ("23503".equals(sqlState)) {
            return error(HttpStatus.CONFLICT, ErrorCode.RECORD_IN_USE, "The record is linked to other data");
        }
        return error(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_DATA,
                "A required field is missing or has an invalid value");
    }

    private static String sqlState(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && sql.getSQLState() != null) {
                return sql.getSQLState();
            }
        }
        return null;
    }

    // Всё остальное. Если это стандартное исключение Spring MVC (405, 415, 404 на несуществующий
    // путь, нет параметра, слишком большой файл и т.п.), отдаём его собственный статус. Остальное -
    // реальный сбой: пишем stack trace в консоль и отвечаем 500.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorBody> handleUnexpected(Exception ex) {
        if (ex instanceof ErrorResponse errorResponse) {
            int status = errorResponse.getStatusCode().value();
            return ResponseEntity.status(status)
                    .body(ErrorBody.of(status, codeForStatus(status), errorResponse.getBody().getDetail()));
        }
        log.error("Unhandled exception", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR, "Internal server error");
    }

    private static ErrorCode codeForStatus(int status) {
        return switch (status) {
            case 404 -> ErrorCode.ENDPOINT_NOT_FOUND;
            case 405 -> ErrorCode.METHOD_NOT_ALLOWED;
            case 503 -> ErrorCode.SERVICE_UNAVAILABLE;
            case 413 -> ErrorCode.PAYLOAD_TOO_LARGE;
            case 409 -> ErrorCode.CONFLICT;
            default -> status >= 500 ? ErrorCode.INTERNAL_ERROR : ErrorCode.BAD_REQUEST;
        };
    }

    private static ResponseEntity<ErrorBody> error(HttpStatus status, ErrorCode code, String message) {
        return ResponseEntity.status(status).body(ErrorBody.of(status.value(), code, message));
    }
}
