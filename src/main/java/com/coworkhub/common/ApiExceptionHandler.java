package com.coworkhub.common;

import java.time.Clock;

import com.coworkhub.reservation.BookingException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
class ApiExceptionHandler {

    private final Clock clock;

    ApiExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    @ExceptionHandler(BookingException.class)
    ResponseEntity<ApiError> booking(BookingException exception) {
        HttpStatus status = switch (exception.getCode()) {
            case "NO_ENCONTRADO" -> HttpStatus.NOT_FOUND;
            case "HORARIO_INVALIDO", "HORARIO_PASADO", "SOLICITUD_INVALIDA" -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.CONFLICT;
        };
        return response(status, exception.getCode(), exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> integrity() {
        return response(HttpStatus.CONFLICT, "CONFLICTO_DATOS",
                "Ya existe un dato único con ese valor o el recurso está en uso");
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> forbidden(AccessDeniedException exception) {
        return response(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", exception.getMessage());
    }

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<ApiError> credentials(BadCredentialsException exception) {
        return response(HttpStatus.UNAUTHORIZED, "CREDENCIALES_INVALIDAS", exception.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HandlerMethodValidationException.class,
            HttpMessageNotReadableException.class, ServletRequestBindingException.class,
            MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiError> invalid() {
        return response(HttpStatus.BAD_REQUEST, "SOLICITUD_INVALIDA", "Revisá los campos y el formato de la solicitud");
    }

    private ResponseEntity<ApiError> response(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ApiError(message, code, clock.instant()));
    }
}
