package com.esfocar.evaluaciones.controller;

import java.util.List;

import com.esfocar.evaluaciones.dto.EvaluacionDtos.EnsayoDetalle;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.EnsayoResumen;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.InicioSimulacro;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.IntentoResumen;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.PerfilUsuario;
import com.esfocar.evaluaciones.service.EvaluacionService;
import com.esfocar.evaluaciones.service.UsuarioClient;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ensayos")
@RequiredArgsConstructor
public class EnsayoController {

    private final EvaluacionService evaluacionService;
    private final UsuarioClient usuarioClient;

    @GetMapping
    public ResponseEntity<List<EnsayoResumen>> listar(
            @RequestHeader(value = "Authorization", required = false)
            String authorization) {
        usuarioClient.validarSesion(authorization);
        return ResponseEntity.ok(evaluacionService.listarEnsayos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EnsayoDetalle> detalle(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @PathVariable Integer id) {
        usuarioClient.validarSesion(authorization);
        return ResponseEntity.ok(evaluacionService.obtenerEnsayo(id));
    }

    @PostMapping("/{id}/intentos")
    public ResponseEntity<IntentoResumen> iniciar(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @PathVariable Integer id) {
        PerfilUsuario usuario = usuarioClient.validarSesion(authorization);
        InicioSimulacro inicio = evaluacionService.iniciarSimulacro(
                id,
                usuario.idUsuario());
        return ResponseEntity.status(
                        inicio.creado() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(inicio.intento());
    }

    @GetMapping("/{id}/intento-en-progreso")
    public ResponseEntity<IntentoResumen> intentoEnProgreso(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @PathVariable Integer id) {
        PerfilUsuario usuario = usuarioClient.validarSesion(authorization);
        return ResponseEntity.ok(evaluacionService.obtenerIntentoEnProgreso(
                id,
                usuario.idUsuario()));
    }
}
