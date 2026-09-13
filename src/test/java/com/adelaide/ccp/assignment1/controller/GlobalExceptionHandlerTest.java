package com.adelaide.ccp.assignment1.controller;

import com.adelaide.ccp.assignment1.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// -= Tests =-
// assignment1api.yaml requires a 500 ErrorResponse (message is a required field) on every
// documented endpoint -> confirms an unhandled exception still matches the schema exactly.
class GlobalExceptionHandlerTest {

    @Test
    void unhandledExceptionProducesSpecCompliantErrorResponse() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/v1/admin/uptime");

        ResponseEntity<ErrorResponse> response = handler.handleUnexpectedError(
                new RuntimeException("boom"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        ErrorResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(500);
        assertThat(body.error()).isEqualTo("Internal Server Error");
        assertThat(body.message()).isNotBlank();
        assertThat(body.path()).isEqualTo("/api/v1/admin/uptime");
        assertThat(body.timestamp()).isNotNull();
    }
}
