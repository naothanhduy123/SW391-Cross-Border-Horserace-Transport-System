package com.example.racetransport.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.example.racetransport.common.exception.ApiException;
import com.example.racetransport.common.exception.BadRequestException;
import com.example.racetransport.common.exception.ConflictException;
import com.example.racetransport.common.exception.ForbiddenException;
import com.example.racetransport.common.exception.GlobalExceptionHandler;
import com.example.racetransport.common.exception.InvalidStateException;
import com.example.racetransport.common.exception.NotFoundException;
import com.example.racetransport.common.response.ApiError;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.BadCredentialsException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/horses/1");

    static Stream<Arguments> businessErrors() {
        return Stream.of(
                Arguments.of(new BadRequestException("Invalid data"), HttpStatus.BAD_REQUEST, "BAD_REQUEST"),
                Arguments.of(new ForbiddenException("Forbidden"), HttpStatus.FORBIDDEN, "FORBIDDEN"),
                Arguments.of(new NotFoundException("Not found"), HttpStatus.NOT_FOUND, "NOT_FOUND"),
                Arguments.of(new ConflictException("Conflict"), HttpStatus.CONFLICT, "CONFLICT"),
                Arguments.of(new InvalidStateException("Invalid state"), HttpStatus.CONFLICT, "INVALID_STATE"));
    }

    @ParameterizedTest
    @MethodSource("businessErrors")
    void businessErrorsUseTheStandardResponse(ApiException exception, HttpStatus status, String code) {
        ResponseEntity<ApiError> response = handler.handleApi(exception, request);

        assertError(response, status, code, exception.getMessage());
    }

    @Test
    void badCredentialsReturnUnauthorized() {
        ResponseEntity<ApiError> response = handler.handleBadCredentials(
                new BadCredentialsException("Authentication failed"), request);

        assertError(response, HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Email hoặc mật khẩu không đúng");
    }

    @Test
    void unexpectedErrorsHideInternalDetails() {
        ResponseEntity<ApiError> response = handler.handleUnexpected(
                new IllegalStateException("Internal database detail"), request);

        assertError(response, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Đã xảy ra lỗi hệ thống, vui lòng thử lại sau");
    }

    private void assertError(ResponseEntity<ApiError> response, HttpStatus status, String code, String message) {
        assertEquals(status, response.getStatusCode());
        ApiError error = response.getBody();
        assertNotNull(error);
        assertEquals(status.value(), error.status());
        assertEquals(code, error.code());
        assertEquals(message, error.message());
        assertEquals(request.getRequestURI(), error.path());
        assertNotNull(error.timestamp());
        assertNull(error.fieldErrors());
    }
}
