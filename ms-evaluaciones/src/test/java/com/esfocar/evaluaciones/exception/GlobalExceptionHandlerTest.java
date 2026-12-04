package com.esfocar.evaluaciones.exception;

import java.sql.SQLException;

import com.esfocar.evaluaciones.dto.EvaluacionDtos.ErrorApi;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.jpa.JpaSystemException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsPostgresBusinessRuleExceptionToBadRequestWithoutLeakingDatabaseDetails() {
        SQLException sqlException = new SQLException(
                "Solo los estudiantes activos pueden realizar ensayos",
                "P0001");

        var response = handler.manejarErrorPersistencia(
                new JpaSystemException(new RuntimeException(sqlException)));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ErrorApi body = response.getBody();
        assertEquals(400, body.estado());
        assertEquals(
                "El usuario no está activo o su rol no está autorizado para realizar evaluaciones",
                body.mensaje());
        assertFalse(body.mensaje().contains("Solo los estudiantes"));
    }

    @Test
    void keepsOrdinaryIntegrityConflictsAsConflict() {
        var response = handler.manejarConflictoIntegridad(
                new DataIntegrityViolationException("duplicate key"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().estado());
        assertEquals(
                "La operación entra en conflicto con datos ya registrados",
                response.getBody().mensaje());
    }

    @Test
    void mapsTriggerBusinessRuleWhenTranslatedAsIntegrityViolation() {
        DataIntegrityViolationException exception = new DataIntegrityViolationException(
                "trigger rejected operation",
                new SQLException("database detail", "P0001"));

        var response = handler.manejarConflictoIntegridad(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().estado());
    }
}
