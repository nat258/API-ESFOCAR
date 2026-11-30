
package com.esfocar.esfocar_api.controller;

import com.esfocar.esfocar_api.dto.RegistroUsuarioDTO;
import com.esfocar.esfocar_api.dto.LoginDTO;
import com.esfocar.esfocar_api.dto.LoginResponseDTO;
import com.esfocar.esfocar_api.dto.UsuarioDTO;

import com.esfocar.esfocar_api.service.UsuarioService;
import com.esfocar.esfocar_api.service.AuthService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UsuarioService usuarioService;
    private final AuthService authService;

  
    // REGISTRAR NUEVO ESTUDIANTE


    @PostMapping("/registro")
    public ResponseEntity<UsuarioDTO> registrarUsuario(
            @Valid @RequestBody RegistroUsuarioDTO dto) { //valid permite validar los datos de entrada del usuario, como correo, run y contrasena, antes de procesar la solicitud, directamente en el controlador, utilizando las anotaciones de validacion definidas en la clase RegistroUsuarioDTO.

        UsuarioDTO usuario =
                usuarioService.registrarUsuario(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(usuario);
    }

    // INICIAR SESION


    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> iniciarSesion(
            @Valid @RequestBody LoginDTO dto) {

        LoginResponseDTO respuesta =
                authService.iniciarSesion(dto);

        return ResponseEntity.ok(respuesta);
    }
}
