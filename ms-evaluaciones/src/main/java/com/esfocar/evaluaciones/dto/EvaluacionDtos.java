package com.esfocar.evaluaciones.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.constraints.NotNull;

public final class EvaluacionDtos {

    private EvaluacionDtos() {
    }

    public record PerfilUsuario(Integer idUsuario, String rol, Boolean activo) {
    }

    public record EnsayoResumen(
            Integer idEnsayo,
            String titulo,
            String descripcion,
            Integer duracionMinutos,
            Integer totalPreguntas,
            String tipoEvaluacion) {
    }

    public record EnsayoDetalle(
            Integer idEnsayo,
            String titulo,
            String descripcion,
            Integer duracionMinutos,
            Integer totalPreguntas,
            String tipoEvaluacion) {
    }

    public record AlternativaPublica(
            Integer idAlternativa,
            String texto,
            Integer orden) {
    }

    public record PreguntaPublica(
            Integer idPregunta,
            String enunciado,
            Integer orden,
            List<AlternativaPublica> alternativas,
            Integer idAlternativaSeleccionada,
            boolean respondida,
            Boolean esCorrecta,
            Integer idAlternativaCorrecta,
            String textoAlternativaCorrecta,
            String retroalimentacion) {
    }

    public record IntentoResumen(
            Integer idIntento,
            Integer idEnsayo,
            String titulo,
            String tipoEvaluacion,
            OffsetDateTime fechaInicio,
            OffsetDateTime fechaTermino,
            String estado,
            boolean expirado) {
    }

    public record RegistrarRespuestaRequest(
            @NotNull Integer idPregunta,
            @NotNull Integer idAlternativa) {
    }

    public record RespuestaCorregida(
            Integer idPregunta,
            Integer idAlternativaSeleccionada,
            boolean esCorrecta,
            Integer idAlternativaCorrecta,
            String textoAlternativaCorrecta,
            String retroalimentacion,
            long respondidas,
            long totalPreguntas) {
    }

    public record Resultado(
            Integer idIntento,
            Integer idEnsayo,
            String ensayo,
            String tipoEvaluacion,
            String estado,
            OffsetDateTime fechaInicio,
            OffsetDateTime fechaTermino,
            long totalPreguntas,
            long respondidas,
            long correctas,
            long incorrectas,
            long sinResponder,
            BigDecimal puntajeTotal,
            BigDecimal puntajeObtenido,
            BigDecimal porcentaje,
            long tiempoSegundos) {
    }

    public record RespuestaRevision(
            Integer idPregunta,
            String enunciado,
            Integer idAlternativaSeleccionada,
            String textoAlternativaSeleccionada,
            Integer idAlternativaCorrecta,
            String textoAlternativaCorrecta,
            boolean esCorrecta,
            String retroalimentacion) {
    }

    public record RevisionIntento(
            Resultado resultado,
            List<RespuestaRevision> respuestas) {
    }

    public record HistorialItem(
            Integer idIntento,
            String tipoEvaluacion,
            String titulo,
            OffsetDateTime fechaRealizacion,
            String estado,
            BigDecimal puntajeObtenido,
            BigDecimal puntajeTotal,
            BigDecimal porcentaje,
            long correctas,
            long incorrectas,
            long sinResponder,
            long tiempoSegundos) {
    }

    public record ProgresoGeneral(
            BigDecimal promedioGeneral,
            BigDecimal mejorResultado,
            BigDecimal ultimoResultado,
            long evaluacionesFinalizadas,
            long evaluacionesAbandonadas) {
    }

    public record RendimientoCategoria(
            Integer idCategoria,
            String categoria,
            long preguntasRespondidas,
            long correctas,
            long incorrectas,
            BigDecimal porcentajeCorrectas) {
    }

    public record EvolucionAcademica(
            LocalDate fecha,
            long evaluaciones,
            BigDecimal porcentajePromedio) {
    }

    public record TriviaHoy(
            LocalDate fecha,
            EnsayoResumen ensayo,
            IntentoResumen intento) {
    }

    public record InicioTrivia(
            IntentoResumen intento,
            boolean creado) {
    }

    public record InicioSimulacro(
            IntentoResumen intento,
            boolean creado) {
    }

    public record ErrorApi(
            OffsetDateTime timestamp,
            int estado,
            String error,
            String mensaje) {
    }
}
