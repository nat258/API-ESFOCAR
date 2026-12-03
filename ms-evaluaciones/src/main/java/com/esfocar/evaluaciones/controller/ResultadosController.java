package com.esfocar.evaluaciones.controller;

import java.util.List;

import com.esfocar.evaluaciones.dto.EvaluacionDtos.EvolucionAcademica;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.HistorialItem;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.PerfilUsuario;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.ProgresoGeneral;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.RendimientoCategoria;
import com.esfocar.evaluaciones.service.EvaluacionService;
import com.esfocar.evaluaciones.service.UsuarioClient;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/resultados")
@RequiredArgsConstructor
public class ResultadosController {

    private final EvaluacionService evaluacionService;
    private final UsuarioClient usuarioClient;

    @GetMapping("/historial")
    public ResponseEntity<List<HistorialItem>> historial(
            @RequestHeader(value = "Authorization", required = false)
            String authorization) {
        PerfilUsuario estudiante = usuarioClient.validarEstudiante(authorization);
        return ResponseEntity.ok(evaluacionService.historial(estudiante.idUsuario()));
    }

    @GetMapping("/progreso")
    public ResponseEntity<ProgresoGeneral> progreso(
            @RequestHeader(value = "Authorization", required = false)
            String authorization) {
        PerfilUsuario estudiante = usuarioClient.validarEstudiante(authorization);
        return ResponseEntity.ok(evaluacionService.progreso(estudiante.idUsuario()));
    }

    @GetMapping("/categorias")
    public ResponseEntity<List<RendimientoCategoria>> categorias(
            @RequestHeader(value = "Authorization", required = false)
            String authorization) {
        PerfilUsuario estudiante = usuarioClient.validarEstudiante(authorization);
        return ResponseEntity.ok(
                evaluacionService.rendimientoCategorias(estudiante.idUsuario()));
    }

    @GetMapping("/evolucion")
    public ResponseEntity<List<EvolucionAcademica>> evolucion(
            @RequestHeader(value = "Authorization", required = false)
            String authorization) {
        PerfilUsuario estudiante = usuarioClient.validarEstudiante(authorization);
        return ResponseEntity.ok(evaluacionService.evolucion(estudiante.idUsuario()));
    }
}
