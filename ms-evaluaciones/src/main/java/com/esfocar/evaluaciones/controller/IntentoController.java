package com.esfocar.evaluaciones.controller;

import java.util.List;

import com.esfocar.evaluaciones.dto.EvaluacionDtos.IntentoResumen;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.PerfilUsuario;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.PreguntaPublica;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.RegistrarRespuestaRequest;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.RespuestaCorregida;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.Resultado;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.RevisionIntento;
import com.esfocar.evaluaciones.service.EvaluacionService;
import com.esfocar.evaluaciones.service.UsuarioClient;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/intentos")
@RequiredArgsConstructor
public class IntentoController {

    private final EvaluacionService evaluacionService;
    private final UsuarioClient usuarioClient;

    @GetMapping("/{id}")
    public ResponseEntity<IntentoResumen> obtener(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @PathVariable Integer id) {
        PerfilUsuario estudiante = usuarioClient.validarEstudiante(authorization);
        return ResponseEntity.ok(
                evaluacionService.obtenerIntento(id, estudiante.idUsuario()));
    }

    @GetMapping("/{id}/preguntas")
    public ResponseEntity<List<PreguntaPublica>> preguntas(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @PathVariable Integer id) {
        PerfilUsuario estudiante = usuarioClient.validarEstudiante(authorization);
        return ResponseEntity.ok(
                evaluacionService.obtenerPreguntas(id, estudiante.idUsuario()));
    }

    @PostMapping("/{id}/respuestas")
    public ResponseEntity<RespuestaCorregida> responder(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @PathVariable Integer id,
            @Valid @RequestBody RegistrarRespuestaRequest solicitud) {
        PerfilUsuario estudiante = usuarioClient.validarEstudiante(authorization);
        return ResponseEntity.ok(evaluacionService.registrarRespuesta(
                id,
                estudiante.idUsuario(),
                solicitud.idPregunta(),
                solicitud.idAlternativa()));
    }

    @PostMapping("/{id}/finalizar")
    public ResponseEntity<IntentoResumen> finalizar(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @PathVariable Integer id) {
        PerfilUsuario estudiante = usuarioClient.validarEstudiante(authorization);
        return ResponseEntity.ok(
                evaluacionService.finalizarIntento(id, estudiante.idUsuario()));
    }

    @PostMapping("/{id}/abandonar")
    public ResponseEntity<IntentoResumen> abandonar(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @PathVariable Integer id) {
        PerfilUsuario estudiante = usuarioClient.validarEstudiante(authorization);
        return ResponseEntity.ok(
                evaluacionService.abandonarIntento(id, estudiante.idUsuario()));
    }

    @GetMapping("/{id}/resultado")
    public ResponseEntity<Resultado> resultado(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @PathVariable Integer id) {
        PerfilUsuario estudiante = usuarioClient.validarEstudiante(authorization);
        return ResponseEntity.ok(
                evaluacionService.obtenerResultado(id, estudiante.idUsuario()));
    }

    @GetMapping("/{id}/revision")
    public ResponseEntity<RevisionIntento> revision(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @PathVariable Integer id) {
        PerfilUsuario estudiante = usuarioClient.validarEstudiante(authorization);
        return ResponseEntity.ok(
                evaluacionService.revisarIntento(id, estudiante.idUsuario()));
    }
}
