package com.fixmyway.exception;

import com.fixmyway.dto.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
        request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/maintenance");
    }

    @Test
    @DisplayName("DataIntegrityViolationException maps to HTTP 409 Conflict with standard ErrorResponse")
    void testHandleDataIntegrityViolationReturnsConflict() {
        // Simulate a database constraint exception with internal database details
        String rawDbError = "ERROR: duplicate key value violates unique constraint \"uk_maintenance_records_complaint_id\"\n" +
                "Detail: Key (complaint_id)=(42) already exists.\n" +
                "org.postgresql.util.PSQLException: Detail: Key (complaint_id)=(42) already exists.";
        DataIntegrityViolationException ex = new DataIntegrityViolationException(rawDbError);

        ResponseEntity<ErrorResponse> response = exceptionHandler.handleDataIntegrityViolation(ex, request);

        assertNotNull(response);
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());

        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(409, body.getStatus());
        assertFalse(body.isSuccess());
        assertEquals("/api/maintenance", body.getPath());
        assertNotNull(body.getTimestamp());

        // Verify standard safe message is returned
        assertEquals("Operation conflicts with an existing record or concurrent request", body.getMessage());

        // Verify internal database and SQL details are NOT leaked to the client
        assertFalse(body.getMessage().contains("uk_maintenance_records_complaint_id"));
        assertFalse(body.getMessage().contains("PSQLException"));
        assertFalse(body.getMessage().contains("Key (complaint_id)=(42)"));
        assertFalse(body.getMessage().contains("duplicate key"));
    }

    @Test
    @DisplayName("IllegalStateException continues to map to HTTP 409 Conflict")
    void testHandleIllegalStateReturnsConflict() {
        IllegalStateException ex = new IllegalStateException("A maintenance record already exists for complaint 42");

        ResponseEntity<ErrorResponse> response = exceptionHandler.handleIllegalState(ex, request);

        assertNotNull(response);
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().getStatus());
        assertEquals("A maintenance record already exists for complaint 42", response.getBody().getMessage());
    }

    @Test
    @DisplayName("Generic Exception continues to map to HTTP 500 without leaking stack trace")
    void testHandleGenericReturnsInternalServerError() {
        Exception ex = new RuntimeException("Unexpected internal failure");

        ResponseEntity<ErrorResponse> response = exceptionHandler.handleGeneric(ex, request);

        assertNotNull(response);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals(500, response.getBody().getStatus());
        assertEquals("An unexpected error occurred. Please try again later.", response.getBody().getMessage());
    }
}
