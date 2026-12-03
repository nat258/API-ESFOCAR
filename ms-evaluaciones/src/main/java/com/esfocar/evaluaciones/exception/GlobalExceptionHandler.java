package com.esfocar.evaluaciones.exception;

import java.time.OffsetDateTime;

import com.esfocar.evaluaciones.dto.EvaluacionDtos.ErrorApi;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {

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
        return respuesta(
                HttpStatus.CONFLICT,
                "La operación entra en conflicto con datos ya registrados");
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
