package com.esfocar.evaluaciones.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.esfocar.evaluaciones.config.EvaluacionConfig;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.AlternativaPublica;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.EnsayoDetalle;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.EnsayoResumen;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.EvolucionAcademica;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.HistorialItem;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.InicioSimulacro;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.IntentoResumen;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.InicioTrivia;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.PreguntaPublica;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.ProgresoGeneral;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.RespuestaCorregida;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.RespuestaRevision;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.Resultado;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.RevisionIntento;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.RendimientoCategoria;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.TriviaHoy;
import com.esfocar.evaluaciones.entity.Alternativa;
import com.esfocar.evaluaciones.entity.Ensayo;
import com.esfocar.evaluaciones.entity.EnsayoPregunta;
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

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class EvaluacionService {

    private static final int CANTIDAD_PREGUNTAS_TRIVIA = 5;

    private final EnsayoRepository ensayoRepository;
    private final EnsayoPreguntaRepository ensayoPreguntaRepository;
    private final IntentoRepository intentoRepository;
    private final PreguntaRepository preguntaRepository;
    private final AlternativaRepository alternativaRepository;
    private final RespuestaRepository respuestaRepository;
    private final ResultadosRepository resultadosRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<EnsayoResumen> listarEnsayos() {
        return ensayoRepository
                .findByTipoEvaluacionAndActivoTrueAndPublicadoTrueOrderByIdEnsayoAsc(
                        TipoEvaluacion.SIMULACRO)
                .stream()
                .map(this::resumenEnsayo)
                .toList();
    }

    @Transactional(readOnly = true)
    public EnsayoDetalle obtenerEnsayo(Integer idEnsayo) {
        Ensayo ensayo = obtenerEnsayoSimulacroPublicado(idEnsayo);
        return new EnsayoDetalle(
                ensayo.getIdEnsayo(),
                ensayo.getTitulo(),
                ensayo.getDescripcion(),
                ensayo.getDuracionMinutos(),
                Math.toIntExact(
                        ensayoPreguntaRepository.countByIdIdEnsayo(idEnsayo)),
                ensayo.getTipoEvaluacion().name());
    }

    @Transactional
    public InicioSimulacro iniciarSimulacro(Integer idEnsayo, Integer idUsuario) {
        Ensayo ensayo = bloquearEnsayoSimulacroPublicado(idEnsayo);
        Intento existente = intentoRepository
                .findFirstByIdUsuarioAndIdEnsayoAndEstadoOrderByFechaInicioDesc(
                        idUsuario,
                        idEnsayo,
                        EstadoIntento.EN_PROGRESO)
                .orElse(null);
        if (existente != null) {
            existente = intentoRepository
                    .bloquearDeUsuario(existente.getIdIntento(), idUsuario)
                    .orElse(null);
        }
        if (existente != null
                && existente.getEstado() == EstadoIntento.EN_PROGRESO
                && finalizarSiExpiro(existente, ensayo)) {
            existente = null;
        }
        if (existente != null && existente.getEstado() == EstadoIntento.EN_PROGRESO) {
            validarIntegridadIntento(existente, ensayo);
            return new InicioSimulacro(resumenIntento(existente, ensayo), false);
        }

        if (ensayoPreguntaRepository.countByIdIdEnsayo(idEnsayo) == 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El ensayo no tiene preguntas disponibles");
        }

        Intento intento = new Intento();
        intento.setIdUsuario(idUsuario);
        intento.setIdEnsayo(idEnsayo);
        intento.setFechaInicio(OffsetDateTime.now(clock));
        intento.setEstado(EstadoIntento.EN_PROGRESO);
        Intento creado = intentoRepository.saveAndFlush(intento);
        return new InicioSimulacro(resumenIntento(creado, ensayo), true);
    }

    @Transactional
    public IntentoResumen obtenerIntentoEnProgreso(Integer idEnsayo, Integer idUsuario) {
        Ensayo ensayo = obtenerEnsayoSimulacroPublicado(idEnsayo);
        Intento candidato = intentoRepository
                .findFirstByIdUsuarioAndIdEnsayoAndEstadoOrderByFechaInicioDesc(
                        idUsuario,
                        idEnsayo,
                        EstadoIntento.EN_PROGRESO)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No hay un intento en progreso para este ensayo"));
        Intento intento = intentoRepository
                .bloquearDeUsuario(candidato.getIdIntento(), idUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No hay un intento en progreso para este ensayo"));
        validarIntegridadIntento(intento, ensayo);
        if (finalizarSiExpiro(intento, ensayo)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No hay un intento en progreso para este ensayo");
        }
        return resumenIntento(intento, ensayo);
    }

    @Transactional
    public TriviaHoy obtenerTriviaHoy(Integer idUsuario) {
        LocalDate hoy = fechaHoy();
        Ensayo ensayo = obtenerOCrearTrivia(hoy);
        Intento intento = intentoRepository.findByIdUsuarioAndFechaTrivia(idUsuario, hoy)
                .orElse(null);
        if (intento != null) {
            validarIntegridadIntento(intento, ensayo);
        }
        return new TriviaHoy(
                hoy,
                resumenEnsayo(ensayo),
                intento == null ? null : resumenIntento(intento, ensayo));
    }

    @Transactional
    public InicioTrivia iniciarTriviaHoy(Integer idUsuario) {
        LocalDate hoy = fechaHoy();
        Ensayo ensayo = obtenerOCrearTrivia(hoy);

        int creados = intentoRepository.crearTriviaSiNoExiste(
                idUsuario,
                ensayo.getIdEnsayo(),
                OffsetDateTime.now(clock),
                hoy);

        Intento intento = intentoRepository
                .findByIdUsuarioAndFechaTrivia(idUsuario, hoy)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "No fue posible iniciar la trivia diaria"));
        validarIntegridadIntento(intento, ensayo);
        return new InicioTrivia(
                resumenIntento(intento, ensayo),
                creados > 0);
    }

    @Transactional
    public IntentoResumen obtenerIntento(Integer idIntento, Integer idUsuario) {
        Intento intento = obtenerIntentoDeUsuario(idIntento, idUsuario);
        Ensayo ensayo = obtenerEnsayoPorId(intento.getIdEnsayo());
        return resumenIntento(intento, ensayo);
    }

    @Transactional
    public List<PreguntaPublica> obtenerPreguntas(Integer idIntento, Integer idUsuario) {
        Intento intento = obtenerIntentoDeUsuario(idIntento, idUsuario);
        validarEnProgreso(intento);
        Ensayo ensayo = obtenerEnsayoPorId(intento.getIdEnsayo());
        validarIntegridadIntento(intento, ensayo);
        validarDentroDelTiempo(intento, ensayo);

        Map<Integer, PreguntaEnConstruccion> preguntas = new LinkedHashMap<>();
        for (PreguntaRepository.PreguntaAlternativaProjection fila
                : preguntaRepository.cargarPreguntasDeIntento(
                        ensayo.getIdEnsayo(), intento.getIdIntento())) {
            PreguntaEnConstruccion pregunta = preguntas.computeIfAbsent(
                    fila.getIdPregunta(),
                    id -> new PreguntaEnConstruccion(
                            id,
                            fila.getEnunciado(),
                            fila.getOrdenPregunta(),
                            fila.getIdAlternativaSeleccionada(),
                            fila.getEsCorrecta(),
                            fila.getIdAlternativaCorrecta(),
                            fila.getTextoAlternativaCorrecta(),
                            fila.getRetroalimentacion()));
            pregunta.alternativas().add(new AlternativaPublica(
                    fila.getIdAlternativa(),
                    fila.getTextoAlternativa(),
                    fila.getOrdenAlternativa()));
        }

        List<PreguntaPublica> resultado = preguntas.values()
                .stream()
                .map(PreguntaEnConstruccion::construir)
                .toList();
        if (resultado.stream().anyMatch(p -> p.alternativas().size() != 4)) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Una pregunta del ensayo no tiene cuatro alternativas disponibles");
        }
        return resultado;
    }

    @Transactional
    public RespuestaCorregida registrarRespuesta(
            Integer idIntento,
            Integer idUsuario,
            Integer idPregunta,
            Integer idAlternativa) {
        Intento intento = intentoRepository
                .bloquearDeUsuario(idIntento, idUsuario)
                .orElseThrow(() -> noEncontrado());
        validarEnProgreso(intento);
        Ensayo ensayo = obtenerEnsayoPorId(intento.getIdEnsayo());
        validarIntegridadIntento(intento, ensayo);
        if (finalizarSiExpiro(intento, ensayo)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El tiempo permitido para responder este ensayo expiró");
        }

        if (!ensayoPreguntaRepository.existsById(
                new EnsayoPreguntaId(ensayo.getIdEnsayo(), idPregunta))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La pregunta no pertenece a este ensayo");
        }

        Pregunta pregunta = preguntaRepository.findById(idPregunta)
                .filter(p -> Boolean.TRUE.equals(p.getActivo()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "La pregunta no está disponible"));

        Alternativa seleccionada = alternativaRepository
                .findByIdAlternativaAndIdPregunta(idAlternativa, idPregunta)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La alternativa no pertenece a la pregunta"));

        if (respuestaRepository
                .findByIdIntentoAndIdPregunta(idIntento, idPregunta)
                .isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La pregunta ya fue respondida en este intento");
        }

        Alternativa correcta = alternativaRepository.buscarCorrecta(idPregunta)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "La pregunta no tiene una alternativa correcta configurada"));

        Respuesta respuesta = new Respuesta();
        respuesta.setIdIntento(idIntento);
        respuesta.setIdPregunta(idPregunta);
        respuesta.setIdAlternativa(idAlternativa);
        respuesta.setFechaRespuesta(OffsetDateTime.now(clock));
        respuestaRepository.saveAndFlush(respuesta);

        return new RespuestaCorregida(
                idPregunta,
                idAlternativa,
                Boolean.TRUE.equals(seleccionada.getEsCorrecta()),
                correcta.getIdAlternativa(),
                correcta.getTexto(),
                pregunta.getRetroalimentacion(),
                respuestaRepository.countByIdIntento(idIntento),
                ensayoPreguntaRepository.countByIdIdEnsayo(ensayo.getIdEnsayo()));
    }

    @Transactional
    public IntentoResumen finalizarIntento(Integer idIntento, Integer idUsuario) {
        Intento intento = intentoRepository
                .bloquearDeUsuario(idIntento, idUsuario)
                .orElseThrow(() -> noEncontrado());
        validarEnProgreso(intento);
        validarIntegridadIntento(intento, obtenerEnsayoPorId(intento.getIdEnsayo()));

        intento.setEstado(EstadoIntento.FINALIZADO);
        intento.setFechaTermino(OffsetDateTime.now(clock));
        Intento finalizado = intentoRepository.saveAndFlush(intento);
        return resumenIntento(finalizado, obtenerEnsayoPorId(finalizado.getIdEnsayo()));
    }

    @Transactional
    public IntentoResumen abandonarIntento(Integer idIntento, Integer idUsuario) {
        Intento intento = intentoRepository
                .bloquearDeUsuario(idIntento, idUsuario)
                .orElseThrow(() -> noEncontrado());
        validarEnProgreso(intento);
        validarIntegridadIntento(intento, obtenerEnsayoPorId(intento.getIdEnsayo()));

        intento.setEstado(EstadoIntento.ABANDONADO);
        intento.setFechaTermino(OffsetDateTime.now(clock));
        Intento abandonado = intentoRepository.saveAndFlush(intento);
        return resumenIntento(abandonado, obtenerEnsayoPorId(abandonado.getIdEnsayo()));
    }

    @Transactional
    public Resultado obtenerResultado(Integer idIntento, Integer idUsuario) {
        Intento intento = obtenerIntentoDeUsuario(idIntento, idUsuario);
        if (intento.getEstado() != EstadoIntento.FINALIZADO) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El resultado estará disponible al finalizar la evaluación");
        }
        return cargarResultado(idIntento);
    }

    @Transactional(readOnly = true)
    public RevisionIntento revisarIntento(Integer idIntento, Integer idUsuario) {
        Intento intento = obtenerIntentoDeUsuario(idIntento, idUsuario);
        if (intento.getEstado() != EstadoIntento.FINALIZADO) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La revisión estará disponible al finalizar la evaluación");
        }

        List<RespuestaRevision> revision = new ArrayList<>();
        for (EnsayoPregunta asignacion : ensayoPreguntaRepository
                .findByIdIdEnsayoOrderByOrdenAsc(intento.getIdEnsayo())) {
            Integer idPregunta = asignacion.getId().getIdPregunta();
            Pregunta pregunta = preguntaRepository.findById(idPregunta)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.INTERNAL_SERVER_ERROR,
                            "No fue posible cargar una pregunta del ensayo"));
            Respuesta respuesta = respuestaRepository
                    .findByIdIntentoAndIdPregunta(idIntento, idPregunta)
                    .orElse(null);
            Alternativa seleccionada = respuesta == null
                    ? null
                    : alternativaRepository.findById(respuesta.getIdAlternativa())
                            .orElse(null);
            Alternativa correcta = alternativaRepository.buscarCorrecta(idPregunta)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.INTERNAL_SERVER_ERROR,
                            "La pregunta no tiene una alternativa correcta configurada"));

            revision.add(new RespuestaRevision(
                    idPregunta,
                    pregunta.getEnunciado(),
                    seleccionada == null ? null : seleccionada.getIdAlternativa(),
                    seleccionada == null ? null : seleccionada.getTexto(),
                    correcta.getIdAlternativa(),
                    correcta.getTexto(),
                    seleccionada != null
                            && Boolean.TRUE.equals(seleccionada.getEsCorrecta()),
                    pregunta.getRetroalimentacion()));
        }
        return new RevisionIntento(cargarResultado(idIntento), revision);
    }

    @Transactional(readOnly = true)
    public List<HistorialItem> historial(Integer idUsuario) {
        return resultadosRepository.historialUsuario(idUsuario)
                .stream()
                .map(this::historialItem)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProgresoGeneral progreso(Integer idUsuario) {
        List<ResultadosRepository.ResultadoProjection> historial =
                resultadosRepository.historialUsuario(idUsuario);
        List<ResultadosRepository.ResultadoProjection> finalizados = historial.stream()
                .filter(item -> EstadoIntento.FINALIZADO.name().equals(item.getEstado()))
                .toList();

        BigDecimal promedio = finalizados.isEmpty()
                ? BigDecimal.ZERO.setScale(2)
                : finalizados.stream()
                        .map(item -> cero(item.getPorcentaje()))
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(finalizados.size()), 2, RoundingMode.HALF_UP);
        BigDecimal mejor = finalizados.stream()
                .map(item -> cero(item.getPorcentaje()))
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO.setScale(2));
        BigDecimal ultimo = finalizados.isEmpty()
                ? BigDecimal.ZERO.setScale(2)
                : cero(finalizados.getFirst().getPorcentaje());
        long abandonados = historial.stream()
                .filter(item -> EstadoIntento.ABANDONADO.name().equals(item.getEstado()))
                .count();

        return new ProgresoGeneral(
                promedio,
                mejor,
                ultimo,
                finalizados.size(),
                abandonados);
    }

    @Transactional(readOnly = true)
    public List<RendimientoCategoria> rendimientoCategorias(Integer idUsuario) {
        return resultadosRepository.rendimientoCategorias(idUsuario)
                .stream()
                .map(item -> new RendimientoCategoria(
                        item.getIdCategoria(),
                        item.getCategoria(),
                        valor(item.getPreguntasRespondidas()),
                        valor(item.getCorrectas()),
                        valor(item.getIncorrectas()),
                        cero(item.getPorcentajeCorrectas())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EvolucionAcademica> evolucion(Integer idUsuario) {
        return resultadosRepository.evolucion(idUsuario)
                .stream()
                .map(item -> new EvolucionAcademica(
                        item.getFecha(),
                        valor(item.getEvaluaciones()),
                        cero(item.getPorcentajePromedio())))
                .toList();
    }

    private Ensayo obtenerOCrearTrivia(LocalDate fecha) {
        ensayoRepository.crearTriviaSiNoExiste(
                "Trivia diaria " + fecha,
                "Trivia diaria de cinco preguntas",
                fecha);
        Ensayo ensayo = ensayoRepository
                .findByTipoEvaluacionAndFechaTrivia(TipoEvaluacion.TRIVIA, fecha)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "No fue posible preparar la trivia diaria"));
        ensayo = ensayoRepository.bloquearPorId(ensayo.getIdEnsayo())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "No fue posible bloquear la trivia diaria"));
        validarTrivia(ensayo, fecha);

        long asignadas = ensayoPreguntaRepository.countByIdIdEnsayo(ensayo.getIdEnsayo());
        if (Boolean.TRUE.equals(ensayo.getPublicado())) {
            if (asignadas != CANTIDAD_PREGUNTAS_TRIVIA
                    || ensayoPreguntaRepository.contarPreguntasTriviaInvalidas(
                            ensayo.getIdEnsayo()) != 0) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "La trivia publicada no tiene cinco preguntas válidas");
            }
        } else {
            if (intentoRepository.existsByIdEnsayo(ensayo.getIdEnsayo())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "No se puede modificar la composición de una trivia con intentos");
            }
            if (asignadas < CANTIDAD_PREGUNTAS_TRIVIA) {
                ensayoPreguntaRepository.asignarPreguntasTrivia(
                        ensayo.getIdEnsayo(),
                        fecha,
                        asignadas,
                        CANTIDAD_PREGUNTAS_TRIVIA - Math.toIntExact(asignadas));
            }
            ensayoPreguntaRepository.flush();
            asignadas = ensayoPreguntaRepository.countByIdIdEnsayo(ensayo.getIdEnsayo());
            if (asignadas != CANTIDAD_PREGUNTAS_TRIVIA
                    || ensayoPreguntaRepository.contarPreguntasTriviaInvalidas(
                            ensayo.getIdEnsayo()) != 0) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "No hay cinco preguntas activas con cuatro alternativas y una correcta para la trivia");
            }
            ensayo.setPublicado(true);
            ensayo = ensayoRepository.saveAndFlush(ensayo);
        }
        if (asignadas != CANTIDAD_PREGUNTAS_TRIVIA
                || !Boolean.TRUE.equals(ensayo.getPublicado())
                || !Boolean.TRUE.equals(ensayo.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "No fue posible publicar la trivia diaria");
        }
        return ensayo;
    }

    private void validarTrivia(Ensayo ensayo, LocalDate fecha) {
        if (ensayo.getTipoEvaluacion() != TipoEvaluacion.TRIVIA
                || !fecha.equals(ensayo.getFechaTrivia())
                || ensayo.getIdUsuarioCreador() != null
                || !Integer.valueOf(0).equals(ensayo.getDuracionMinutos())) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "La trivia diaria tiene datos incompatibles con su tipo");
        }
    }

    private LocalDate fechaHoy() {
        return LocalDate.now(clock.withZone(EvaluacionConfig.ZONA_EVALUACIONES));
    }

    private Ensayo obtenerEnsayoSimulacroPublicado(Integer idEnsayo) {
        Ensayo ensayo = ensayoRepository
                .findByIdEnsayoAndTipoEvaluacionAndActivoTrueAndPublicadoTrue(
                        idEnsayo,
                        TipoEvaluacion.SIMULACRO)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Ensayo publicado no encontrado"));
        validarSimulacro(ensayo);
        return ensayo;
    }

    private Ensayo bloquearEnsayoSimulacroPublicado(Integer idEnsayo) {
        Ensayo ensayo = ensayoRepository.bloquearPorId(idEnsayo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Ensayo publicado no encontrado"));
        if (!Boolean.TRUE.equals(ensayo.getActivo())
                || !Boolean.TRUE.equals(ensayo.getPublicado())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Ensayo publicado no encontrado");
        }
        validarSimulacro(ensayo);
        return ensayo;
    }

    private void validarSimulacro(Ensayo ensayo) {
        if (ensayo.getTipoEvaluacion() != TipoEvaluacion.SIMULACRO
                || ensayo.getFechaTrivia() != null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Ensayo publicado no encontrado");
        }
    }

    private Ensayo obtenerEnsayoPorId(Integer idEnsayo) {
        return ensayoRepository.findById(idEnsayo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Evaluación no encontrada"));
    }

    private Intento obtenerIntentoDeUsuario(Integer idIntento, Integer idUsuario) {
        Intento intento = intentoRepository.findByIdIntentoAndIdUsuario(idIntento, idUsuario)
                .orElseThrow(() -> noEncontrado());
        Ensayo ensayo = obtenerEnsayoPorId(intento.getIdEnsayo());
        validarIntegridadIntento(intento, ensayo);
        finalizarSiExpiro(intento, ensayo);
        return intento;
    }

    private void validarIntegridadIntento(Intento intento, Ensayo ensayo) {
        boolean esTrivia = ensayo.getTipoEvaluacion() == TipoEvaluacion.TRIVIA;
        if ((esTrivia && (ensayo.getFechaTrivia() == null
                        || !ensayo.getFechaTrivia().equals(intento.getFechaTrivia())))
                || (!esTrivia && intento.getFechaTrivia() != null)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La fecha de trivia del intento no coincide con su evaluación");
        }
    }

    private void validarEnProgreso(Intento intento) {
        if (intento.getEstado() != EstadoIntento.EN_PROGRESO) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El intento ya fue finalizado o abandonado");
        }
    }

    private void validarDentroDelTiempo(Intento intento, Ensayo ensayo) {
        if (finalizarSiExpiro(intento, ensayo)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El tiempo permitido para responder este ensayo expiró");
        }
    }

    private boolean finalizarSiExpiro(Intento intento, Ensayo ensayo) {
        if (intento.getEstado() != EstadoIntento.EN_PROGRESO
                || ensayo.getTipoEvaluacion() != TipoEvaluacion.SIMULACRO
                || ensayo.getDuracionMinutos() == null) {
            return false;
        }

        OffsetDateTime fechaLimite = intento.getFechaInicio()
                .plusMinutes(ensayo.getDuracionMinutos());
        if (OffsetDateTime.now(clock).isBefore(fechaLimite)) {
            return false;
        }

        intento.setEstado(EstadoIntento.FINALIZADO);
        intento.setFechaTermino(fechaLimite);
        intentoRepository.saveAndFlush(intento);
        return true;
    }

    private IntentoResumen resumenIntento(Intento intento, Ensayo ensayo) {
        boolean expirado = intento.getEstado() == EstadoIntento.EN_PROGRESO
                && ensayo.getTipoEvaluacion() == TipoEvaluacion.SIMULACRO
                && ensayo.getDuracionMinutos() != null
                && !OffsetDateTime.now(clock).isBefore(
                        intento.getFechaInicio()
                                .plusMinutes(ensayo.getDuracionMinutos()));
        return new IntentoResumen(
                intento.getIdIntento(),
                ensayo.getIdEnsayo(),
                ensayo.getTitulo(),
                ensayo.getTipoEvaluacion().name(),
                intento.getFechaInicio(),
                intento.getFechaTermino(),
                intento.getEstado().name(),
                expirado);
    }

    private EnsayoResumen resumenEnsayo(Ensayo ensayo) {
        return new EnsayoResumen(
                ensayo.getIdEnsayo(),
                ensayo.getTitulo(),
                ensayo.getDescripcion(),
                ensayo.getDuracionMinutos(),
                Math.toIntExact(
                        ensayoPreguntaRepository.countByIdIdEnsayo(ensayo.getIdEnsayo())),
                ensayo.getTipoEvaluacion().name());
    }

    private Resultado cargarResultado(Integer idIntento) {
        ResultadosRepository.ResultadoProjection item =
                resultadosRepository.resumenIntento(idIntento)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Resultado no encontrado"));
        return resultado(item);
    }

    private Resultado resultado(ResultadosRepository.ResultadoProjection item) {
        return new Resultado(
                item.getIdIntento(),
                item.getIdEnsayo(),
                item.getEnsayo(),
                item.getTipoEvaluacion(),
                item.getEstado(),
                fechaEvaluacion(item.getFechaInicio()),
                fechaEvaluacion(item.getFechaTermino()),
                valor(item.getTotalPreguntas()),
                valor(item.getRespondidas()),
                valor(item.getCorrectas()),
                valor(item.getIncorrectas()),
                valor(item.getSinResponder()),
                cero(item.getPuntajeTotal()),
                cero(item.getPuntajeObtenido()),
                cero(item.getPorcentaje()),
                valor(item.getTiempoSegundos()));
    }

    private HistorialItem historialItem(
            ResultadosRepository.ResultadoProjection item) {
        return new HistorialItem(
                item.getIdIntento(),
                item.getTipoEvaluacion(),
                item.getEnsayo(),
                item.getFechaTermino() == null
                        ? fechaEvaluacion(item.getFechaInicio())
                        : fechaEvaluacion(item.getFechaTermino()),
                item.getEstado(),
                cero(item.getPuntajeObtenido()),
                cero(item.getPuntajeTotal()),
                cero(item.getPorcentaje()),
                valor(item.getCorrectas()),
                valor(item.getIncorrectas()),
                valor(item.getSinResponder()),
                valor(item.getTiempoSegundos()));
    }

    private OffsetDateTime fechaEvaluacion(Instant instante) {
        return instante == null
                ? null
                : instante.atZone(EvaluacionConfig.ZONA_EVALUACIONES).toOffsetDateTime();
    }

    private ResponseStatusException noEncontrado() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "El intento no existe para el usuario autenticado");
    }

    private long valor(Long numero) {
        return numero == null ? 0 : numero;
    }

    private BigDecimal cero(BigDecimal numero) {
        return numero == null ? BigDecimal.ZERO.setScale(2) : numero;
    }

    private static final class PreguntaEnConstruccion {
        private final Integer idPregunta;
        private final String enunciado;
        private final Integer orden;
        private final Integer idAlternativaSeleccionada;
        private final Boolean esCorrecta;
        private final Integer idAlternativaCorrecta;
        private final String textoAlternativaCorrecta;
        private final String retroalimentacion;
        private final List<AlternativaPublica> alternativas = new ArrayList<>();

        private PreguntaEnConstruccion(
                Integer idPregunta,
                String enunciado,
                Integer orden,
                Integer idAlternativaSeleccionada,
                Boolean esCorrecta,
                Integer idAlternativaCorrecta,
                String textoAlternativaCorrecta,
                String retroalimentacion) {
            this.idPregunta = idPregunta;
            this.enunciado = enunciado;
            this.orden = orden;
            this.idAlternativaSeleccionada = idAlternativaSeleccionada;
            this.esCorrecta = esCorrecta;
            this.idAlternativaCorrecta = idAlternativaCorrecta;
            this.textoAlternativaCorrecta = textoAlternativaCorrecta;
            this.retroalimentacion = retroalimentacion;
        }

        private List<AlternativaPublica> alternativas() {
            return alternativas;
        }

        private PreguntaPublica construir() {
            return new PreguntaPublica(
                    idPregunta,
                    enunciado,
                    orden,
                    List.copyOf(alternativas),
                    idAlternativaSeleccionada,
                    idAlternativaSeleccionada != null,
                    esCorrecta,
                    idAlternativaCorrecta,
                    textoAlternativaCorrecta,
                    retroalimentacion);
        }
    }
}
