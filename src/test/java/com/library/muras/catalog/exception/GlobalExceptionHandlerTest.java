package com.library.muras.catalog.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void missingRequiredColumnIsBadRequest() {
        var response = handler.handleDataIntegrity(violation("23502"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void duplicateIsConflict() {
        var response = handler.handleDataIntegrity(violation("23505"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void foreignKeyIsConflict() {
        var response = handler.handleDataIntegrity(violation("23503"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void unknownPathIsNotReportedAsMissingRecord() {
        var response = handler.handleUnexpected(new NoResourceFoundException(HttpMethod.POST, "/auth/me/password", "auth/me/password"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().code()).isEqualTo(ErrorCode.ENDPOINT_NOT_FOUND);
    }

    @Test
    void fieldErrorsCarryTheBrokenRule() throws Exception {
        record Form(String newPassword) {
        }
        var result = new BeanPropertyBindingResult(new Form("short"), "form");
        result.addError(new FieldError("form", "newPassword", "short", false, new String[]{"Size"},
                new Object[]{new DefaultMessageSourceResolvable("newPassword"), 72, 8}, "size must be between 8 and 72"));
        result.addError(new FieldError("form", "currentPassword", "", false, new String[]{"NotBlank"},
                new Object[]{new DefaultMessageSourceResolvable("currentPassword")}, "must not be blank"));
        var method = new MethodParameter(Object.class.getMethod("equals", Object.class), 0);

        var response = handler.handleValidation(new MethodArgumentNotValidException(method, result));

        assertThat(response.getBody().fields())
                .containsEntry("newPassword", "Size:8:72")
                .containsEntry("currentPassword", "NotBlank");
    }

    private static DataIntegrityViolationException violation(String sqlState) {
        return new DataIntegrityViolationException("db error", new SQLException("db error", sqlState));
    }
}
