
package com.esfocar.esfocar_api.controller;

import com.esfocar.esfocar_api.dto.UsuarioDTO;
import com.esfocar.esfocar_api.dto.ActualizarUsuarioDTO;
import com.esfocar.esfocar_api.service.UsuarioService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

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

        Integer idUsuario = Integer.valueOf( // Obtener el ID del usuario autenticado desde el objeto Authentication proporcionado por Spring Security, que contiene información sobre el usuario actualmente autenticado, incluyendo su nombre de usuario (en este caso, el ID del usuario).   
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

    
    // BUSCAR ESTUDIANTE POR ID
    // SOLO ADMINISTRADOR
    

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioDTO> buscarEstudiante(
            @PathVariable("id") Integer id) {

        return ResponseEntity.ok(
                obtenerEstudiante(id));
    }

    // ACTUALIZAR ESTUDIANTE
    // SOLO ADMINISTRADOR
    

    @PutMapping("/{id}")
    public ResponseEntity<UsuarioDTO> actualizarEstudiante(
            @PathVariable("id") Integer id,
            @Valid @RequestBody ActualizarUsuarioDTO dto) {

        // Verificar que corresponda a un estudiante
        obtenerEstudiante(id);

        UsuarioDTO usuario =
                usuarioService.actualizarUsuario(id, dto);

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

   
    // VERIFICAR ROL DEL USUARIO CONSULTADO
    

    private UsuarioDTO obtenerEstudiante(Integer id) {

        UsuarioDTO usuario =
                usuarioService.buscarPorId(id);

        if (!"ESTUDIANTE".equals(usuario.getRol())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Estudiante no encontrado");
        }

        return usuario;
    }
}
