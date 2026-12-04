package com.esfocar.evaluaciones.exception;

import java.time.OffsetDateTime;
import java.sql.SQLException;

import com.esfocar.evaluaciones.dto.EvaluacionDtos.ErrorApi;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorApi> manejarEstado(ResponseStatusException exception) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        return ResponseEntity.status(status)
                .body(new ErrorApi(
                        OffsetDateTime.now(),
                        status.value(),
                        status.getReasonPhrase(),
                        exception.getReason()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorApi> manejarValidacion(
            MethodArgumentNotValidException exception) {
        String mensaje = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("La solicitud contiene datos inválidos");
        return respuesta(HttpStatus.BAD_REQUEST, mensaje);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorApi> manejarConflictoIntegridad(
            DataIntegrityViolationException exception) {
        if (contieneSqlState(exception, "P0001")) {
            LOGGER.warn("PostgreSQL rechazó la operación por una regla de negocio.");
            return respuesta(
                    HttpStatus.BAD_REQUEST,
                    "El usuario no está activo o su rol no está autorizado para realizar evaluaciones");
        }
        LOGGER.warn("La operación produjo un conflicto de integridad de datos.");
        return respuesta(
                HttpStatus.CONFLICT,
                "La operación entra en conflicto con datos ya registrados");
    }

    @ExceptionHandler({DataAccessException.class, TransactionSystemException.class})
    public ResponseEntity<ErrorApi> manejarErrorPersistencia(RuntimeException exception) {
        if (contieneSqlState(exception, "P0001")) {
            LOGGER.warn("PostgreSQL rechazó la operación por una regla de negocio.");
            return respuesta(
                    HttpStatus.BAD_REQUEST,
                    "El usuario no está activo o su rol no está autorizado para realizar evaluaciones");
        }
        LOGGER.error("Error no controlado al acceder a la persistencia.", exception);
        return respuesta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "No fue posible procesar la operación en la base de datos");
    }

    private boolean contieneSqlState(Throwable exception, String sqlState) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException
                    && sqlState.equals(sqlException.getSQLState())) {
                return true;
            }
        }
        return false;
    }

    private ResponseEntity<ErrorApi> respuesta(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status)
                .body(new ErrorApi(
                        OffsetDateTime.now(),
                        status.value(),
                        status.getReasonPhrase(),
                        mensaje));
    }
}
