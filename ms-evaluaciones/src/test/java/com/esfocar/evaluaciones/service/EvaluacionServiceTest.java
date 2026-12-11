package com.esfocar.evaluaciones.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import com.esfocar.evaluaciones.config.EvaluacionConfig;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.RespuestaCorregida;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.InicioSimulacro;
import com.esfocar.evaluaciones.entity.Alternativa;
import com.esfocar.evaluaciones.entity.Ensayo;
import com.esfocar.evaluaciones.entity.EnsayoPreguntaId;
import com.esfocar.evaluaciones.entity.EstadoIntento;
import com.esfocar.evaluaciones.entity.Intento;
import com.esfocar.evaluaciones.entity.Pregunta;
import com.esfocar.evaluaciones.entity.Respuesta;
import com.esfocar.evaluaciones.entity.TipoEvaluacion;
import com.esfocar.evaluaciones.repository.AlternativaRepository;
import com.esfocar.evaluaciones.repository.EnsayoPreguntaRepository;
import com.esfocar.evaluaciones.repository.EnsayoRepository;
import com.esfocar.evaluaciones.repository.IntentoRepository;
import com.esfocar.evaluaciones.repository.PreguntaRepository;
import com.esfocar.evaluaciones.repository.RespuestaRepository;
import com.esfocar.evaluaciones.repository.ResultadosRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EvaluacionServiceTest {

    private static final Integer INTENTO_ID = 10;
    private static final Integer USUARIO_ID = 21;
    private static final Integer ENSAYO_ID = 3;
    private static final Integer PREGUNTA_ID = 7;
    private static final Integer ALTERNATIVA_ID = 31;
    private static final Integer ALTERNATIVA_CORRECTA_ID = 32;

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-12-03T16:00:00Z"),
            ZoneId.of("America/Santiago"));

    private EnsayoRepository ensayoRepository;
    private EnsayoPreguntaRepository ensayoPreguntaRepository;
    private IntentoRepository intentoRepository;
    private PreguntaRepository preguntaRepository;
    private AlternativaRepository alternativaRepository;
    private RespuestaRepository respuestaRepository;
    private ResultadosRepository resultadosRepository;
    private EvaluacionService service;

    @BeforeEach
    void setUp() {
        ensayoRepository = mock(EnsayoRepository.class);
        ensayoPreguntaRepository = mock(EnsayoPreguntaRepository.class);
        intentoRepository = mock(IntentoRepository.class);
        preguntaRepository = mock(PreguntaRepository.class);
        alternativaRepository = mock(AlternativaRepository.class);
        respuestaRepository = mock(RespuestaRepository.class);
        resultadosRepository = mock(ResultadosRepository.class);
        service = new EvaluacionService(
                ensayoRepository,
                ensayoPreguntaRepository,
                intentoRepository,
                preguntaRepository,
                alternativaRepository,
                respuestaRepository,
                resultadosRepository,
                clock);
    }

    @Test
    void returnsImmediateFeedbackForCorrectAndIncorrectAnswers() {
        prepararRespuesta(true);

        RespuestaCorregida correcta = service.registrarRespuesta(
                INTENTO_ID, USUARIO_ID, PREGUNTA_ID, ALTERNATIVA_ID);

        assertTrue(correcta.esCorrecta());
        assertEquals(ALTERNATIVA_CORRECTA_ID, correcta.idAlternativaCorrecta());
        assertEquals("Explicación guardada", correcta.retroalimentacion());
        assertEquals(1, correcta.respondidas());
        assertEquals(5, correcta.totalPreguntas());
        verify(respuestaRepository).saveAndFlush(any(Respuesta.class));

        setUp();
        prepararRespuesta(false);
        RespuestaCorregida incorrecta = service.registrarRespuesta(
                INTENTO_ID, USUARIO_ID, PREGUNTA_ID, ALTERNATIVA_ID);

        assertFalse(incorrecta.esCorrecta());
        assertEquals("Alternativa correcta", incorrecta.textoAlternativaCorrecta());
        assertEquals("Explicación guardada", incorrecta.retroalimentacion());
    }

    @Test
    void rejectsAlternativeThatDoesNotBelongToQuestion() {
        prepararRespuesta(true);
        when(alternativaRepository.findByIdAlternativaAndIdPregunta(
                ALTERNATIVA_ID, PREGUNTA_ID)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarRespuesta(
                        INTENTO_ID, USUARIO_ID, PREGUNTA_ID, ALTERNATIVA_ID));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(respuestaRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsQuestionThatDoesNotBelongToEssay() {
        prepararRespuesta(true);
        when(ensayoPreguntaRepository.existsById(
                new EnsayoPreguntaId(ENSAYO_ID, PREGUNTA_ID)))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarRespuesta(
                        INTENTO_ID, USUARIO_ID, PREGUNTA_ID, ALTERNATIVA_ID));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(respuestaRepository, never()).saveAndFlush(any());
    }

    @Test
    void preventsDuplicateAnswers() {
        prepararRespuesta(true);
        when(respuestaRepository.findByIdIntentoAndIdPregunta(
                INTENTO_ID, PREGUNTA_ID))
                .thenReturn(Optional.of(new Respuesta()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarRespuesta(
                        INTENTO_ID, USUARIO_ID, PREGUNTA_ID, ALTERNATIVA_ID));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(respuestaRepository, never()).saveAndFlush(any());
    }

    @Test
    void doesNotAllowAccessToAnotherUsersAttempt() {
        Integer adminId = 7;
        when(intentoRepository.bloquearDeUsuario(INTENTO_ID, adminId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarRespuesta(
                        INTENTO_ID, adminId, PREGUNTA_ID, ALTERNATIVA_ID));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(intentoRepository).bloquearDeUsuario(INTENTO_ID, adminId);
        verify(respuestaRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsFinalizedAttemptsAndAttemptsPastTheirDeadline() {
        Intento abandonado = intento(EstadoIntento.ABANDONADO, 1);
        when(intentoRepository.bloquearDeUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(abandonado));
        ResponseStatusException abandonadoException = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarRespuesta(
                        INTENTO_ID, USUARIO_ID, PREGUNTA_ID, ALTERNATIVA_ID));
        assertEquals(HttpStatus.CONFLICT, abandonadoException.getStatusCode());

        Intento finalizado = intento(EstadoIntento.FINALIZADO, 1);
        when(intentoRepository.bloquearDeUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(finalizado));

        ResponseStatusException finalizadoException = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarRespuesta(
                        INTENTO_ID, USUARIO_ID, PREGUNTA_ID, ALTERNATIVA_ID));
        assertEquals(HttpStatus.CONFLICT, finalizadoException.getStatusCode());

        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        Intento vencido = intento(
                EstadoIntento.EN_PROGRESO,
                ENSAYO_ID,
                OffsetDateTime.now(clock).minusMinutes(16));
        when(intentoRepository.bloquearDeUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(vencido));
        when(ensayoRepository.findById(ENSAYO_ID))
                .thenReturn(Optional.of(ensayo));
        when(ensayoPreguntaRepository.existsById(any(EnsayoPreguntaId.class)))
                .thenReturn(true);

        ResponseStatusException vencidoException = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarRespuesta(
                        INTENTO_ID, USUARIO_ID, PREGUNTA_ID, ALTERNATIVA_ID));
        assertEquals(HttpStatus.CONFLICT, vencidoException.getStatusCode());
        assertEquals(EstadoIntento.FINALIZADO, vencido.getEstado());
        assertEquals(
                vencido.getFechaInicio().plusMinutes(15),
                vencido.getFechaTermino());
        verify(intentoRepository).saveAndFlush(vencido);
        verify(respuestaRepository, never()).saveAndFlush(any());
    }

    @Test
    void expiresAtTheExactDeadline() {
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        Intento intento = intento(
                EstadoIntento.EN_PROGRESO,
                ENSAYO_ID,
                OffsetDateTime.now(clock).minusMinutes(15));
        when(intentoRepository.bloquearDeUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(intento));
        when(ensayoRepository.findById(ENSAYO_ID)).thenReturn(Optional.of(ensayo));

        ResponseStatusException respuesta = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarRespuesta(
                        INTENTO_ID, USUARIO_ID, PREGUNTA_ID, ALTERNATIVA_ID));

        assertEquals(HttpStatus.CONFLICT, respuesta.getStatusCode());
        assertEquals(EstadoIntento.FINALIZADO, intento.getEstado());
        assertEquals(
                intento.getFechaInicio().plusMinutes(15),
                intento.getFechaTermino());
        verify(intentoRepository).saveAndFlush(intento);
        verify(respuestaRepository, never()).saveAndFlush(any());
    }

    @Test
    void deadlineUsesTheAbsoluteInstantAcrossOffsets() {
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        Intento intento = intento(
                EstadoIntento.EN_PROGRESO,
                ENSAYO_ID,
                OffsetDateTime.parse("2026-12-03T12:45:00-03:00"));
        Clock clockUtc = Clock.fixed(
                Instant.parse("2026-12-03T16:00:00Z"),
                ZoneId.of("UTC"));
        EvaluacionService serviceUtc = new EvaluacionService(
                ensayoRepository,
                ensayoPreguntaRepository,
                intentoRepository,
                preguntaRepository,
                alternativaRepository,
                respuestaRepository,
                resultadosRepository,
                clockUtc);
        when(intentoRepository.bloquearDeUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(intento));
        when(ensayoRepository.findById(ENSAYO_ID)).thenReturn(Optional.of(ensayo));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> serviceUtc.registrarRespuesta(
                        INTENTO_ID, USUARIO_ID, PREGUNTA_ID, ALTERNATIVA_ID));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(EstadoIntento.FINALIZADO, intento.getEstado());
        assertEquals(
                Instant.parse("2026-12-03T16:00:00Z"),
                intento.getFechaTermino().toInstant());
    }

    @Test
    void allowsAResponseBeforeTheDeadline() {
        prepararRespuesta(true);

        RespuestaCorregida respuesta = service.registrarRespuesta(
                INTENTO_ID, USUARIO_ID, PREGUNTA_ID, ALTERNATIVA_ID);

        assertTrue(respuesta.esCorrecta());
        verify(respuestaRepository).saveAndFlush(any(Respuesta.class));
    }

    @Test
    void finalizesAnAttemptUsingServerTime() {
        Intento intento = intento(
                EstadoIntento.EN_PROGRESO,
                ENSAYO_ID,
                OffsetDateTime.now(clock).minusMinutes(16));
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        when(intentoRepository.bloquearDeUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(intento));
        when(intentoRepository.saveAndFlush(intento)).thenReturn(intento);
        when(ensayoRepository.findById(ENSAYO_ID)).thenReturn(Optional.of(ensayo));
        when(ensayoPreguntaRepository.countByIdIdEnsayo(ENSAYO_ID)).thenReturn(5L);

        var resultado = service.finalizarIntento(INTENTO_ID, USUARIO_ID);

        assertEquals("FINALIZADO", resultado.estado());
        assertEquals(OffsetDateTime.now(clock), intento.getFechaTermino());
    }

    @Test
    void abandonsOnlyTheOwnedInProgressAttempt() {
        Intento intento = intento(EstadoIntento.EN_PROGRESO, ENSAYO_ID);
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        when(intentoRepository.bloquearDeUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(intento));
        when(intentoRepository.saveAndFlush(intento)).thenReturn(intento);
        when(ensayoRepository.findById(ENSAYO_ID)).thenReturn(Optional.of(ensayo));

        var resultado = service.abandonarIntento(INTENTO_ID, USUARIO_ID);

        assertEquals("ABANDONADO", resultado.estado());
        assertEquals(OffsetDateTime.now(clock), intento.getFechaTermino());
        verify(intentoRepository).bloquearDeUsuario(INTENTO_ID, USUARIO_ID);
    }

    @Test
    void calculatesAndReturnsFinalScoreFromDatabaseResults() {
        Intento intento = intento(EstadoIntento.FINALIZADO, 1);
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        ensayo.setIdEnsayo(1);
        Instant fechaInicio = Instant.parse("2026-12-03T13:00:00Z");
        Instant fechaTermino = Instant.parse("2026-12-03T13:05:00Z");
        when(intentoRepository.findByIdIntentoAndIdUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(intento));
        when(ensayoRepository.findById(1)).thenReturn(Optional.of(ensayo));
        ResultadosRepository.ResultadoProjection projection =
                resultadoProjection(fechaInicio, fechaTermino);
        when(resultadosRepository.resumenIntento(INTENTO_ID))
                .thenReturn(Optional.of(projection));

        var resultado = service.obtenerResultado(INTENTO_ID, USUARIO_ID);

        assertEquals(new BigDecimal("60.00"), resultado.porcentaje());
        assertEquals(1, resultado.sinResponder());
        assertEquals(new BigDecimal("3"), resultado.puntajeObtenido());
        assertEquals(300, resultado.tiempoSegundos());
        assertEquals(
                fechaInicio.atZone(EvaluacionConfig.ZONA_EVALUACIONES).toOffsetDateTime(),
                resultado.fechaInicio());
        assertEquals(
                fechaTermino.atZone(EvaluacionConfig.ZONA_EVALUACIONES).toOffsetDateTime(),
                resultado.fechaTermino());
        assertEquals(fechaInicio, resultado.fechaInicio().toInstant());
        assertEquals(fechaTermino, resultado.fechaTermino().toInstant());
    }

    @Test
    void preservesNullResultDates() {
        Intento intento = intento(EstadoIntento.FINALIZADO, 1);
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        ensayo.setIdEnsayo(1);
        when(intentoRepository.findByIdIntentoAndIdUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(intento));
        when(ensayoRepository.findById(1)).thenReturn(Optional.of(ensayo));
        ResultadosRepository.ResultadoProjection projection =
                resultadoProjection(null, null);
        when(resultadosRepository.resumenIntento(INTENTO_ID))
                .thenReturn(Optional.of(projection));

        var resultado = service.obtenerResultado(INTENTO_ID, USUARIO_ID);

        assertNull(resultado.fechaInicio());
        assertNull(resultado.fechaTermino());
    }

    @Test
    void historyFallsBackToStartWhenEndDateIsNullAndPreservesTheInstant() {
        Instant fechaInicio = Instant.parse("2026-12-03T13:00:00Z");
        ResultadosRepository.ResultadoProjection projection =
                resultadoProjection(fechaInicio, null);
        when(resultadosRepository.historialUsuario(USUARIO_ID))
                .thenReturn(List.of(projection));

        var item = service.historial(USUARIO_ID).getFirst();

        assertEquals(
                fechaInicio.atZone(EvaluacionConfig.ZONA_EVALUACIONES).toOffsetDateTime(),
                item.fechaRealizacion());
        assertEquals(fechaInicio, item.fechaRealizacion().toInstant());
    }

    @Test
    void returnsTheExistingDailyTriviaAttemptForTheAuthenticatedStudent() {
        LocalDate hoy = LocalDate.now(clock);
        Ensayo trivia = ensayo(TipoEvaluacion.TRIVIA);
        trivia.setIdEnsayo(51);
        trivia.setFechaTrivia(hoy);
        Intento existente = intento(EstadoIntento.FINALIZADO, 51);
        existente.setFechaTrivia(hoy);

        when(ensayoRepository.findByTipoEvaluacionAndFechaTrivia(
                TipoEvaluacion.TRIVIA, hoy))
                .thenReturn(Optional.of(trivia));
        when(ensayoRepository.bloquearPorId(51)).thenReturn(Optional.of(trivia));
        when(ensayoPreguntaRepository.countByIdIdEnsayo(51)).thenReturn(5L);
        when(intentoRepository.findByIdUsuarioAndFechaTrivia(USUARIO_ID, hoy))
                .thenReturn(Optional.of(existente));

        var respuesta = service.obtenerTriviaHoy(USUARIO_ID);

        assertEquals(hoy, respuesta.fecha());
        assertEquals(51, respuesta.ensayo().idEnsayo());
        assertNotNull(respuesta.intento());
        assertEquals("FINALIZADO", respuesta.intento().estado());
        verify(ensayoRepository).crearTriviaSiNoExiste(
                "Trivia diaria " + hoy,
                "Trivia diaria de cinco preguntas",
                hoy);
    }

    @Test
    void returnsExistingDailyAttemptWhenStartIsRepeated() {
        LocalDate hoy = LocalDate.now(clock);
        Ensayo trivia = ensayo(TipoEvaluacion.TRIVIA);
        trivia.setIdEnsayo(51);
        trivia.setFechaTrivia(hoy);
        Intento existente = intento(EstadoIntento.EN_PROGRESO, 51);
        existente.setFechaTrivia(hoy);
        when(ensayoRepository.findByTipoEvaluacionAndFechaTrivia(
                TipoEvaluacion.TRIVIA, hoy))
                .thenReturn(Optional.of(trivia));
        when(ensayoRepository.bloquearPorId(51))
                .thenReturn(Optional.of(trivia));
        when(ensayoPreguntaRepository.countByIdIdEnsayo(51))
                .thenReturn(5L);
        when(intentoRepository.findByIdUsuarioAndFechaTrivia(USUARIO_ID, hoy))
                .thenReturn(Optional.of(existente));

        when(intentoRepository.crearTriviaSiNoExiste(
                USUARIO_ID,
                51,
                OffsetDateTime.now(clock),
                hoy))
                .thenReturn(0);

        var inicio = service.iniciarTriviaHoy(USUARIO_ID);

        assertFalse(inicio.creado());
        assertEquals(INTENTO_ID, inicio.intento().idIntento());
        verify(intentoRepository).crearTriviaSiNoExiste(
                USUARIO_ID,
                51,
                OffsetDateTime.now(clock),
                hoy);
    }

    @Test
    void createsTriviaUnpublishedAssignsAndFlushesQuestionsThenPublishesIt() {
        LocalDate hoy = LocalDate.now(clock);
        Ensayo trivia = ensayo(TipoEvaluacion.TRIVIA);
        trivia.setIdEnsayo(51);
        trivia.setFechaTrivia(hoy);
        trivia.setPublicado(false);
        Intento intento = intento(EstadoIntento.EN_PROGRESO, 51);
        intento.setFechaTrivia(hoy);

        when(ensayoRepository.findByTipoEvaluacionAndFechaTrivia(
                TipoEvaluacion.TRIVIA, hoy))
                .thenReturn(Optional.of(trivia));
        when(ensayoRepository.bloquearPorId(51)).thenReturn(Optional.of(trivia));
        when(ensayoPreguntaRepository.countByIdIdEnsayo(51))
                .thenReturn(0L, 5L);
        when(ensayoPreguntaRepository.asignarPreguntasTrivia(51, hoy, 0, 5))
                .thenReturn(5);
        when(ensayoPreguntaRepository.contarPreguntasTriviaInvalidas(51))
                .thenReturn(0L);
        when(intentoRepository.existsByIdEnsayo(51)).thenReturn(false);
        when(ensayoRepository.saveAndFlush(trivia)).thenReturn(trivia);
        when(intentoRepository.crearTriviaSiNoExiste(
                USUARIO_ID, 51, OffsetDateTime.now(clock), hoy))
                .thenReturn(1);
        when(intentoRepository.findByIdUsuarioAndFechaTrivia(USUARIO_ID, hoy))
                .thenReturn(Optional.of(intento));

        var inicio = service.iniciarTriviaHoy(USUARIO_ID);

        assertTrue(inicio.creado());
        assertTrue(trivia.getPublicado());
        var orden = inOrder(ensayoRepository, ensayoPreguntaRepository, intentoRepository);
        orden.verify(ensayoRepository).crearTriviaSiNoExiste(
                "Trivia diaria " + hoy, "Trivia diaria de cinco preguntas", hoy);
        orden.verify(ensayoRepository).bloquearPorId(51);
        orden.verify(ensayoPreguntaRepository).asignarPreguntasTrivia(51, hoy, 0, 5);
        orden.verify(ensayoPreguntaRepository).flush();
        orden.verify(ensayoPreguntaRepository).contarPreguntasTriviaInvalidas(51);
        orden.verify(ensayoRepository).saveAndFlush(trivia);
        orden.verify(intentoRepository).crearTriviaSiNoExiste(
                USUARIO_ID, 51, OffsetDateTime.now(clock), hoy);
    }

    @Test
    void simulatorStartCannotStartTriviaAndBypassItsDailyLimit() {
        Ensayo trivia = ensayo(TipoEvaluacion.TRIVIA);
        trivia.setIdEnsayo(51);
        when(ensayoRepository.bloquearPorId(51)).thenReturn(Optional.of(trivia));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.iniciarSimulacro(51, USUARIO_ID));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(intentoRepository, never()).saveAndFlush(any());
    }

    @Test
    void createsASimulationAttemptWhenNoAttemptIsInProgress() {
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        when(ensayoRepository.bloquearPorId(ENSAYO_ID)).thenReturn(Optional.of(ensayo));
        when(intentoRepository
                .findFirstByIdUsuarioAndIdEnsayoAndEstadoOrderByFechaInicioDesc(
                        USUARIO_ID, ENSAYO_ID, EstadoIntento.EN_PROGRESO))
                .thenReturn(Optional.empty());
        when(ensayoPreguntaRepository.countByIdIdEnsayo(ENSAYO_ID)).thenReturn(5L);
        when(intentoRepository.saveAndFlush(any(Intento.class)))
                .thenAnswer(invocation -> {
                    Intento intento = invocation.getArgument(0);
                    intento.setIdIntento(INTENTO_ID);
                    return intento;
                });

        InicioSimulacro inicio = service.iniciarSimulacro(ENSAYO_ID, USUARIO_ID);

        assertTrue(inicio.creado());
        assertEquals(INTENTO_ID, inicio.intento().idIntento());
        assertEquals("EN_PROGRESO", inicio.intento().estado());
        verify(ensayoRepository).bloquearPorId(ENSAYO_ID);
        verify(intentoRepository).saveAndFlush(any(Intento.class));
    }

    @Test
    void returnsTheExistingInProgressAttemptInsteadOfCreatingADuplicate() {
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        Intento existente = intento(EstadoIntento.EN_PROGRESO, ENSAYO_ID);
        when(ensayoRepository.bloquearPorId(ENSAYO_ID)).thenReturn(Optional.of(ensayo));
        when(intentoRepository
                .findFirstByIdUsuarioAndIdEnsayoAndEstadoOrderByFechaInicioDesc(
                        USUARIO_ID, ENSAYO_ID, EstadoIntento.EN_PROGRESO))
                .thenReturn(Optional.of(existente));
        when(intentoRepository.bloquearDeUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(existente));

        InicioSimulacro inicio = service.iniciarSimulacro(ENSAYO_ID, USUARIO_ID);

        assertFalse(inicio.creado());
        assertEquals(INTENTO_ID, inicio.intento().idIntento());
        assertFalse(inicio.intento().expirado());
        verify(intentoRepository, never()).saveAndFlush(any());
        verify(ensayoPreguntaRepository, never()).countByIdIdEnsayo(ENSAYO_ID);
    }

    @Test
    void closesAnExpiredAttemptAndCreatesANewOne() {
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        Intento existente = intento(
                EstadoIntento.EN_PROGRESO,
                ENSAYO_ID,
                OffsetDateTime.now(clock).minusMinutes(16));
        when(ensayoRepository.bloquearPorId(ENSAYO_ID)).thenReturn(Optional.of(ensayo));
        when(intentoRepository
                .findFirstByIdUsuarioAndIdEnsayoAndEstadoOrderByFechaInicioDesc(
                        USUARIO_ID, ENSAYO_ID, EstadoIntento.EN_PROGRESO))
                .thenReturn(Optional.of(existente));
        when(intentoRepository.bloquearDeUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(existente));
        when(intentoRepository.saveAndFlush(any(Intento.class)))
                .thenAnswer(invocation -> {
                    Intento intento = invocation.getArgument(0);
                    if (intento.getIdIntento() == null) {
                        intento.setIdIntento(11);
                    }
                    return intento;
                });
        when(ensayoPreguntaRepository.countByIdIdEnsayo(ENSAYO_ID)).thenReturn(5L);

        InicioSimulacro inicio = service.iniciarSimulacro(ENSAYO_ID, USUARIO_ID);

        assertTrue(inicio.creado());
        assertEquals(11, inicio.intento().idIntento());
        assertEquals(EstadoIntento.FINALIZADO, existente.getEstado());
        assertEquals(
                existente.getFechaInicio().plusMinutes(15),
                existente.getFechaTermino());
        verify(intentoRepository).saveAndFlush(existente);
        verify(intentoRepository, times(2)).saveAndFlush(any(Intento.class));
    }

    @Test
    void expiredAttemptIsNoLongerReturnedAsInProgress() {
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        Intento vencido = intento(
                EstadoIntento.EN_PROGRESO,
                ENSAYO_ID,
                OffsetDateTime.now(clock).minusMinutes(16));
        when(ensayoRepository.findByIdEnsayoAndTipoEvaluacionAndActivoTrueAndPublicadoTrue(
                ENSAYO_ID, TipoEvaluacion.SIMULACRO))
                .thenReturn(Optional.of(ensayo));
        when(intentoRepository
                .findFirstByIdUsuarioAndIdEnsayoAndEstadoOrderByFechaInicioDesc(
                        USUARIO_ID, ENSAYO_ID, EstadoIntento.EN_PROGRESO))
                .thenReturn(Optional.of(vencido));
        when(intentoRepository.bloquearDeUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(vencido));
        when(intentoRepository.saveAndFlush(vencido)).thenReturn(vencido);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.obtenerIntentoEnProgreso(ENSAYO_ID, USUARIO_ID));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals(EstadoIntento.FINALIZADO, vencido.getEstado());
        assertEquals(
                vencido.getFechaInicio().plusMinutes(15),
                vencido.getFechaTermino());
        verify(intentoRepository).saveAndFlush(vencido);
    }

    @Test
    void expiredAttemptRemainsAvailableForHistoryAfterItIsClosed() {
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        Intento vencido = intento(
                EstadoIntento.EN_PROGRESO,
                ENSAYO_ID,
                OffsetDateTime.now(clock).minusMinutes(16));
        when(intentoRepository.findByIdIntentoAndIdUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(vencido));
        when(ensayoRepository.findById(ENSAYO_ID)).thenReturn(Optional.of(ensayo));
        when(intentoRepository.saveAndFlush(vencido)).thenReturn(vencido);

        var recuperado = service.obtenerIntento(INTENTO_ID, USUARIO_ID);

        assertEquals("FINALIZADO", recuperado.estado());
        assertFalse(recuperado.expirado());
        assertEquals(
                vencido.getFechaInicio().plusMinutes(15),
                recuperado.fechaTermino());
        verify(intentoRepository).saveAndFlush(vencido);
    }

    @Test
    void usesTheSantiagoDateAtTheLocalMidnightBoundary() {
        LocalDate fechaSantiago = LocalDate.of(2026, 12, 3);
        Ensayo trivia = ensayo(TipoEvaluacion.TRIVIA);
        trivia.setIdEnsayo(51);
        trivia.setFechaTrivia(fechaSantiago);
        Clock limiteSantiago = Clock.fixed(
                Instant.parse("2026-12-04T02:59:59Z"),
                ZoneId.of("UTC"));
        EvaluacionService servicioConLimite = new EvaluacionService(
                ensayoRepository,
                ensayoPreguntaRepository,
                intentoRepository,
                preguntaRepository,
                alternativaRepository,
                respuestaRepository,
                resultadosRepository,
                limiteSantiago);
        when(ensayoRepository.findByTipoEvaluacionAndFechaTrivia(
                TipoEvaluacion.TRIVIA, fechaSantiago))
                .thenReturn(Optional.of(trivia));
        when(ensayoRepository.bloquearPorId(51)).thenReturn(Optional.of(trivia));
        when(ensayoPreguntaRepository.countByIdIdEnsayo(51)).thenReturn(5L);
        when(ensayoPreguntaRepository.contarPreguntasTriviaInvalidas(51)).thenReturn(0L);
        when(intentoRepository.findByIdUsuarioAndFechaTrivia(USUARIO_ID, fechaSantiago))
                .thenReturn(Optional.empty());

        var hoy = servicioConLimite.obtenerTriviaHoy(USUARIO_ID);

        assertEquals(fechaSantiago, hoy.fecha());
    }

    @Test
    void doesNotPublishTriviaIfItsQuestionsAreInvalid() {
        LocalDate hoy = LocalDate.now(clock);
        Ensayo trivia = ensayo(TipoEvaluacion.TRIVIA);
        trivia.setIdEnsayo(51);
        trivia.setFechaTrivia(hoy);
        trivia.setPublicado(false);
        when(ensayoRepository.findByTipoEvaluacionAndFechaTrivia(
                TipoEvaluacion.TRIVIA, hoy))
                .thenReturn(Optional.of(trivia));
        when(ensayoRepository.bloquearPorId(51)).thenReturn(Optional.of(trivia));
        when(ensayoPreguntaRepository.countByIdIdEnsayo(51))
                .thenReturn(0L, 5L);
        when(intentoRepository.existsByIdEnsayo(51)).thenReturn(false);
        when(ensayoPreguntaRepository.asignarPreguntasTrivia(51, hoy, 0, 5))
                .thenReturn(5);
        when(ensayoPreguntaRepository.contarPreguntasTriviaInvalidas(51))
                .thenReturn(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.obtenerTriviaHoy(USUARIO_ID));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        assertFalse(trivia.getPublicado());
        verify(ensayoRepository, never()).saveAndFlush(trivia);
        verify(intentoRepository, never()).crearTriviaSiNoExiste(
                any(), any(), any(), any());
    }

    @Test
    void recoversFeedbackOnlyForAnsweredQuestionsInAnOwnedInProgressAttempt() {
        Intento intento = intento(EstadoIntento.EN_PROGRESO, ENSAYO_ID);
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        when(intentoRepository.findByIdIntentoAndIdUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(intento));
        when(ensayoRepository.findById(ENSAYO_ID)).thenReturn(Optional.of(ensayo));
        List<PreguntaRepository.PreguntaAlternativaProjection> filas = List.of(
                fila(7, 1, 70, 31, true, 32, "Correcta 1", "Explicación 1"),
                fila(7, 1, 71, 31, true, 32, "Correcta 1", "Explicación 1"),
                fila(7, 1, 72, 31, true, 32, "Correcta 1", "Explicación 1"),
                fila(7, 1, 73, 31, true, 32, "Correcta 1", "Explicación 1"),
                fila(8, 2, 80, null, null, null, null, null),
                fila(8, 2, 81, null, null, null, null, null),
                fila(8, 2, 82, null, null, null, null, null),
                fila(8, 2, 83, null, null, null, null, null));
        when(preguntaRepository.cargarPreguntasDeIntento(ENSAYO_ID, INTENTO_ID))
                .thenReturn(filas);

        var preguntas = service.obtenerPreguntas(INTENTO_ID, USUARIO_ID);

        assertEquals(2, preguntas.size());
        var respondida = preguntas.getFirst();
        assertTrue(respondida.respondida());
        assertEquals(31, respondida.idAlternativaSeleccionada());
        assertTrue(respondida.esCorrecta());
        assertEquals(32, respondida.idAlternativaCorrecta());
        assertEquals("Correcta 1", respondida.textoAlternativaCorrecta());
        assertEquals("Explicación 1", respondida.retroalimentacion());

        var pendiente = preguntas.get(1);
        assertFalse(pendiente.respondida());
        assertNull(pendiente.esCorrecta());
        assertNull(pendiente.idAlternativaCorrecta());
        assertNull(pendiente.textoAlternativaCorrecta());
        assertNull(pendiente.retroalimentacion());
    }

    @Test
    void findsLatestInProgressSimulationWithoutAttemptId() {
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        Intento intento = intento(EstadoIntento.EN_PROGRESO, ENSAYO_ID);
        when(ensayoRepository.findByIdEnsayoAndTipoEvaluacionAndActivoTrueAndPublicadoTrue(
                ENSAYO_ID, TipoEvaluacion.SIMULACRO))
                .thenReturn(Optional.of(ensayo));
        when(intentoRepository
                .findFirstByIdUsuarioAndIdEnsayoAndEstadoOrderByFechaInicioDesc(
                        USUARIO_ID, ENSAYO_ID, EstadoIntento.EN_PROGRESO))
                .thenReturn(Optional.of(intento));
        when(intentoRepository.bloquearDeUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(intento));

        var recuperado = service.obtenerIntentoEnProgreso(ENSAYO_ID, USUARIO_ID);

        assertEquals(INTENTO_ID, recuperado.idIntento());
        assertEquals("EN_PROGRESO", recuperado.estado());
    }

    @Test
    void reportsExpectedNotFoundWhenThereIsNoInProgressSimulation() {
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        when(ensayoRepository.findByIdEnsayoAndTipoEvaluacionAndActivoTrueAndPublicadoTrue(
                ENSAYO_ID, TipoEvaluacion.SIMULACRO))
                .thenReturn(Optional.of(ensayo));
        when(intentoRepository
                .findFirstByIdUsuarioAndIdEnsayoAndEstadoOrderByFechaInicioDesc(
                        USUARIO_ID, ENSAYO_ID, EstadoIntento.EN_PROGRESO))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.obtenerIntentoEnProgreso(ENSAYO_ID, USUARIO_ID));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void rejectsTriviaAttemptsWhoseDateDoesNotMatchTheEssay() {
        LocalDate hoy = LocalDate.now(clock);
        Intento intento = intento(EstadoIntento.EN_PROGRESO, 51);
        intento.setFechaTrivia(hoy.minusDays(1));
        Ensayo trivia = ensayo(TipoEvaluacion.TRIVIA);
        trivia.setIdEnsayo(51);
        trivia.setFechaTrivia(hoy);
        when(intentoRepository.findByIdIntentoAndIdUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(intento));
        when(ensayoRepository.findById(51)).thenReturn(Optional.of(trivia));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.obtenerIntento(INTENTO_ID, USUARIO_ID));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void rejectsTriviaDateOnSimulationAttempts() {
        Intento intento = intento(EstadoIntento.EN_PROGRESO, ENSAYO_ID);
        intento.setFechaTrivia(LocalDate.now(clock));
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        when(intentoRepository.findByIdIntentoAndIdUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(intento));
        when(ensayoRepository.findById(ENSAYO_ID)).thenReturn(Optional.of(ensayo));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.obtenerIntento(INTENTO_ID, USUARIO_ID));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void aSimulationWithoutDurationHasNoDeadline() {
        Intento intento = intento(EstadoIntento.EN_PROGRESO, ENSAYO_ID);
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        ensayo.setDuracionMinutos(null);
        when(intentoRepository.findByIdIntentoAndIdUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(intento));
        when(ensayoRepository.findById(ENSAYO_ID)).thenReturn(Optional.of(ensayo));

        var resumen = service.obtenerIntento(INTENTO_ID, USUARIO_ID);

        assertFalse(resumen.expirado());
    }

    @Test
    void scopesTheHistoryQueryToTheAuthenticatedUserId() {
        when(resultadosRepository.historialUsuario(USUARIO_ID)).thenReturn(List.of());

        assertTrue(service.historial(USUARIO_ID).isEmpty());

        verify(resultadosRepository).historialUsuario(USUARIO_ID);
    }

    @Test
    void calculatesProgressOnlyFromTheAuthenticatedUsersHistory() {
        Integer adminId = 7;
        ResultadosRepository.ResultadoProjection finalizado =
                resultadoProjection(
                        Instant.parse("2026-12-03T13:00:00Z"),
                        Instant.parse("2026-12-03T13:05:00Z"));
        when(finalizado.getPorcentaje()).thenReturn(new BigDecimal("80.00"));
        ResultadosRepository.ResultadoProjection abandonado =
                resultadoProjection(
                        Instant.parse("2026-12-02T13:00:00Z"),
                        Instant.parse("2026-12-02T13:05:00Z"));
        when(abandonado.getEstado()).thenReturn("ABANDONADO");
        when(resultadosRepository.historialUsuario(adminId))
                .thenReturn(List.of(finalizado, abandonado));

        var progreso = service.progreso(adminId);

        assertEquals(new BigDecimal("80.00"), progreso.promedioGeneral());
        assertEquals(new BigDecimal("80.00"), progreso.mejorResultado());
        assertEquals(new BigDecimal("80.00"), progreso.ultimoResultado());
        assertEquals(1, progreso.evaluacionesFinalizadas());
        assertEquals(1, progreso.evaluacionesAbandonadas());
        verify(resultadosRepository).historialUsuario(adminId);
    }

    private void prepararRespuesta(boolean respuestaCorrecta) {
        Intento intento = intento(
                EstadoIntento.EN_PROGRESO,
                ENSAYO_ID,
                OffsetDateTime.now(clock).minusMinutes(1));
        Ensayo ensayo = ensayo(TipoEvaluacion.SIMULACRO);
        Pregunta pregunta = new Pregunta();
        pregunta.setIdPregunta(PREGUNTA_ID);
        pregunta.setActivo(true);
        pregunta.setRetroalimentacion("Explicación guardada");
        Alternativa seleccionada = alternativaRepositoryRespuesta(
                ALTERNATIVA_ID,
                respuestaCorrecta);
        Alternativa correcta = alternativaRepositoryRespuesta(
                ALTERNATIVA_CORRECTA_ID,
                true);

        when(intentoRepository.bloquearDeUsuario(INTENTO_ID, USUARIO_ID))
                .thenReturn(Optional.of(intento));
        when(ensayoRepository.findById(ENSAYO_ID)).thenReturn(Optional.of(ensayo));
        when(ensayoPreguntaRepository.existsById(
                new EnsayoPreguntaId(ENSAYO_ID, PREGUNTA_ID)))
                .thenReturn(true);
        when(preguntaRepository.findById(PREGUNTA_ID))
                .thenReturn(Optional.of(pregunta));
        when(alternativaRepository.findByIdAlternativaAndIdPregunta(
                ALTERNATIVA_ID, PREGUNTA_ID))
                .thenReturn(Optional.of(seleccionada));
        when(alternativaRepository.buscarCorrecta(PREGUNTA_ID))
                .thenReturn(Optional.of(correcta));
        when(respuestaRepository.findByIdIntentoAndIdPregunta(
                INTENTO_ID, PREGUNTA_ID))
                .thenReturn(Optional.empty());
        when(respuestaRepository.saveAndFlush(any(Respuesta.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(respuestaRepository.countByIdIntento(INTENTO_ID)).thenReturn(1L);
        when(ensayoPreguntaRepository.countByIdIdEnsayo(ENSAYO_ID)).thenReturn(5L);
    }

    private Intento intento(EstadoIntento estado, Integer idEnsayo) {
        return intento(estado, idEnsayo, OffsetDateTime.now(clock).minusMinutes(1));
    }

    private Intento intento(
            EstadoIntento estado,
            Integer idEnsayo,
            OffsetDateTime fechaInicio) {
        Intento intento = new Intento();
        intento.setIdIntento(INTENTO_ID);
        intento.setIdUsuario(USUARIO_ID);
        intento.setIdEnsayo(idEnsayo);
        intento.setEstado(estado);
        intento.setFechaInicio(fechaInicio);
        return intento;
    }

    private Ensayo ensayo(TipoEvaluacion tipo) {
        Ensayo ensayo = new Ensayo();
        ensayo.setIdEnsayo(ENSAYO_ID);
        ensayo.setTitulo("Educación vial básica");
        ensayo.setTipoEvaluacion(tipo);
        ensayo.setDuracionMinutos(tipo == TipoEvaluacion.TRIVIA ? 0 : 15);
        ensayo.setActivo(true);
        ensayo.setPublicado(true);
        return ensayo;
    }

    private PreguntaRepository.PreguntaAlternativaProjection fila(
            Integer idPregunta,
            Integer ordenPregunta,
            Integer idAlternativa,
            Integer idAlternativaSeleccionada,
            Boolean esCorrecta,
            Integer idAlternativaCorrecta,
            String textoAlternativaCorrecta,
            String retroalimentacion) {
        var fila = mock(PreguntaRepository.PreguntaAlternativaProjection.class);
        when(fila.getIdPregunta()).thenReturn(idPregunta);
        when(fila.getEnunciado()).thenReturn("Pregunta " + idPregunta);
        when(fila.getOrdenPregunta()).thenReturn(ordenPregunta);
        when(fila.getIdAlternativa()).thenReturn(idAlternativa);
        when(fila.getTextoAlternativa()).thenReturn("Alternativa " + idAlternativa);
        when(fila.getOrdenAlternativa()).thenReturn(idAlternativa);
        when(fila.getIdAlternativaSeleccionada()).thenReturn(idAlternativaSeleccionada);
        when(fila.getEsCorrecta()).thenReturn(esCorrecta);
        when(fila.getIdAlternativaCorrecta()).thenReturn(idAlternativaCorrecta);
        when(fila.getTextoAlternativaCorrecta()).thenReturn(textoAlternativaCorrecta);
        when(fila.getRetroalimentacion()).thenReturn(retroalimentacion);
        return fila;
    }

    private ResultadosRepository.ResultadoProjection resultadoProjection(
            Instant fechaInicio,
            Instant fechaTermino) {
        var projection = mock(ResultadosRepository.ResultadoProjection.class);
        when(projection.getIdIntento()).thenReturn(INTENTO_ID);
        when(projection.getIdEnsayo()).thenReturn(1);
        when(projection.getEnsayo()).thenReturn("Educación vial básica");
        when(projection.getTipoEvaluacion()).thenReturn("SIMULACRO");
        when(projection.getEstado()).thenReturn("FINALIZADO");
        when(projection.getFechaInicio()).thenReturn(fechaInicio);
        when(projection.getFechaTermino()).thenReturn(fechaTermino);
        when(projection.getTotalPreguntas()).thenReturn(5L);
        when(projection.getRespondidas()).thenReturn(4L);
        when(projection.getCorrectas()).thenReturn(3L);
        when(projection.getIncorrectas()).thenReturn(1L);
        when(projection.getSinResponder()).thenReturn(1L);
        when(projection.getPuntajeTotal()).thenReturn(new BigDecimal("5"));
        when(projection.getPuntajeObtenido()).thenReturn(new BigDecimal("3"));
        when(projection.getPorcentaje()).thenReturn(new BigDecimal("60.00"));
        when(projection.getTiempoSegundos()).thenReturn(300L);
        return projection;
    }

    private Alternativa alternativaRepositoryRespuesta(
            Integer idAlternativa,
            boolean correcta) {
        Alternativa alternativa = new Alternativa();
        alternativa.setIdAlternativa(idAlternativa);
        alternativa.setIdPregunta(PREGUNTA_ID);
        alternativa.setTexto(correcta ? "Alternativa correcta" : "Alternativa elegida");
        alternativa.setEsCorrecta(correcta);
        return alternativa;
    }
}
