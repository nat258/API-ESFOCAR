
package com.esfocar.esfocar_api.exception;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // ERRORES DE VALIDACION DE LOS DTO


    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>>
            manejarValidaciones(
                    MethodArgumentNotValidException ex) {

        Map<String, String> errores = new LinkedHashMap<>();

        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error -> errores.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage()));

        Map<String, Object> respuesta = new LinkedHashMap<>();

        respuesta.put("estado", 400);
        respuesta.put("mensaje", "Datos invalidos");
        respuesta.put("errores", errores);

        return ResponseEntity
                .badRequest()
                .body(respuesta);
    }

    // ERRORES DE LOGICA DE NEGOCIO


    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>>
            manejarResponseStatus(
                    ResponseStatusException ex) {

        Map<String, Object> respuesta = new LinkedHashMap<>();

        respuesta.put(
                "estado",
                ex.getStatusCode().value());

        respuesta.put(
                "mensaje",
                ex.getReason() != null
                        ? ex.getReason()
                        : "No se pudo completar la solicitud");

        return ResponseEntity
                .status(ex.getStatusCode())
                .body(respuesta);
    }

    // ERRORES DE INTEGRIDAD DE BASE DE DATOS


    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>>
            manejarIntegridad(
                    DataIntegrityViolationException ex) {

        Map<String, Object> respuesta = new LinkedHashMap<>();

        respuesta.put("estado", 409);

        respuesta.put(
                "mensaje",
                "Los datos ingresados generan un conflicto "
                + "con los registros existentes");

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(respuesta);
    }

    // ERRORES DE FORMATO JSON
   

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>>
            manejarFormatoInvalido(
                    HttpMessageNotReadableException ex) {

        Map<String, Object> respuesta = new LinkedHashMap<>();

        respuesta.put("estado", 400);

        respuesta.put(
                "mensaje",
                "El formato de los datos enviados no es valido");

        return ResponseEntity
                .badRequest()
                .body(respuesta);
    }
}
