
package com.esfocar.esfocar_api.controller;

import com.esfocar.esfocar_api.dto.UsuarioDTO;
import com.esfocar.esfocar_api.dto.CambiarRolDTO;
import com.esfocar.esfocar_api.dto.ActualizarUsuarioDTO;
import com.esfocar.esfocar_api.service.UsuarioService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    // CONSULTAR PERFIL PROPIO
    @GetMapping("/perfil")
    public ResponseEntity<UsuarioDTO> obtenerPerfil(
            Authentication authentication) {

        Integer idUsuario = Integer.valueOf(
                authentication.getName());

        UsuarioDTO usuario =
                usuarioService.buscarPorId(idUsuario);

        return ResponseEntity.ok(usuario);
    }

    // ACTUALIZAR PERFIL PROPIO
    @PutMapping("/perfil")
    public ResponseEntity<UsuarioDTO> actualizarPerfil(
            Authentication authentication,
            @Valid @RequestBody ActualizarUsuarioDTO dto) {

        Integer idUsuario = Integer.valueOf(
                authentication.getName());

        UsuarioDTO usuario =
                usuarioService.actualizarUsuario(
                        idUsuario, dto);

        return ResponseEntity.ok(usuario);
    }

    // LISTAR ESTUDIANTES
    // SOLO ADMINISTRADOR
    @GetMapping
    public ResponseEntity<List<UsuarioDTO>>
            listarEstudiantes() {

        return ResponseEntity.ok(
                usuarioService.listarEstudiantes());
    }

    // BUSCAR USUARIO POR ID
    // SOLO ADMINISTRADOR
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioDTO> buscarUsuario(
            @PathVariable("id") Integer id) {

        return ResponseEntity.ok(
                usuarioService.buscarPorId(id));
    }

    // ACTUALIZAR USUARIO
    // SOLO ADMINISTRADOR
    @PutMapping("/{id}")
    public ResponseEntity<UsuarioDTO> actualizarUsuario(
            @PathVariable("id") Integer id,
            @Valid @RequestBody ActualizarUsuarioDTO dto) {

        UsuarioDTO usuario =
                usuarioService.actualizarUsuario(id, dto);

        return ResponseEntity.ok(usuario);
    }

    // CAMBIAR ROL
    // SOLO ADMINISTRADOR
    @PutMapping("/{id}/rol")
    public ResponseEntity<UsuarioDTO> cambiarRol(
            @PathVariable("id") Integer id,
            @Valid @RequestBody CambiarRolDTO dto) {

        UsuarioDTO usuario =
                usuarioService.cambiarRol(id, dto);

        return ResponseEntity.ok(usuario);
    }

    // REACTIVAR USUARIO
    // SOLO ADMINISTRADOR
    @PutMapping("/{id}/reactivacion")
    public ResponseEntity<UsuarioDTO> reactivarUsuario(
            @PathVariable("id") Integer id) {

        UsuarioDTO usuario =
                usuarioService.reactivarUsuario(id);

        return ResponseEntity.ok(usuario);
    }

    // DESACTIVAR ESTUDIANTE
    // SOLO ADMINISTRADOR
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivarEstudiante(
            @PathVariable("id") Integer id) {

        usuarioService.desactivarUsuario(id);

        return ResponseEntity.noContent().build();
    }

    // VALIDAR SI UN USUARIO EXISTE Y ESTA ACTIVO
    @GetMapping("/{id}/validacion")
    public ResponseEntity<Void> validarUsuarioActivo(
            @PathVariable Integer id) {

        usuarioService.validarUsuarioActivo(id);

        return ResponseEntity.noContent().build();
    }
}
