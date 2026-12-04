package com.esfocar.evaluaciones.controller;

import com.esfocar.evaluaciones.dto.EvaluacionDtos.IntentoResumen;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.InicioTrivia;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.PerfilUsuario;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.TriviaHoy;
import com.esfocar.evaluaciones.service.EvaluacionService;
import com.esfocar.evaluaciones.service.UsuarioClient;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/trivia")
@RequiredArgsConstructor
public class TriviaController {

    private final EvaluacionService evaluacionService;
    private final UsuarioClient usuarioClient;

    @GetMapping("/hoy")
    public ResponseEntity<TriviaHoy> obtenerHoy(
            @RequestHeader(value = "Authorization", required = false)
            String authorization) {
        PerfilUsuario usuario = usuarioClient.validarSesion(authorization);
        return ResponseEntity.ok(
                evaluacionService.obtenerTriviaHoy(usuario.idUsuario()));
    }

    @PostMapping("/hoy/iniciar")
    public ResponseEntity<IntentoResumen> iniciarHoy(
            @RequestHeader(value = "Authorization", required = false)
            String authorization) {
        PerfilUsuario usuario = usuarioClient.validarSesion(authorization);
        InicioTrivia inicio =
                evaluacionService.iniciarTriviaHoy(usuario.idUsuario());
        return ResponseEntity.status(
                        inicio.creado() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(inicio.intento());
    }
}
