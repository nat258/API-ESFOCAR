package com.esfocar.esfocar_api.service;

import com.esfocar.esfocar_api.entity.Usuario;
import com.esfocar.esfocar_api.repository.RolRepository;
import com.esfocar.esfocar_api.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UsuarioServiceValidationTest {

    private UsuarioRepository usuarioRepository;
    private UsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        usuarioService = new UsuarioService(
                usuarioRepository,
                mock(RolRepository.class),
                mock(PasswordEncoder.class));
    }

    @Test
    void acceptsActiveUser() {
        Usuario usuario = new Usuario();
        usuario.setActivo(true);
        when(usuarioRepository.findById(5)).thenReturn(Optional.of(usuario));

        assertDoesNotThrow(() -> usuarioService.validarUsuarioActivo(5));
    }

    @Test
    void rejectsUnknownUserWithNotFound() {
        when(usuarioRepository.findById(999)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> usuarioService.validarUsuarioActivo(999));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void rejectsInactiveUserWithNotFound() {
        Usuario usuario = new Usuario();
        usuario.setActivo(false);
        when(usuarioRepository.findById(5)).thenReturn(Optional.of(usuario));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> usuarioService.validarUsuarioActivo(5));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }
}
