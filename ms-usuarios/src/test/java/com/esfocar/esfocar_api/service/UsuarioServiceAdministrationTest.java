package com.esfocar.esfocar_api.service;

import com.esfocar.esfocar_api.dto.CambiarRolDTO;
import com.esfocar.esfocar_api.dto.RegistroUsuarioDTO;
import com.esfocar.esfocar_api.entity.Rol;
import com.esfocar.esfocar_api.entity.Usuario;
import com.esfocar.esfocar_api.repository.RolRepository;
import com.esfocar.esfocar_api.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UsuarioServiceAdministrationTest {

    private UsuarioRepository usuarioRepository;
    private RolRepository rolRepository;
    private PasswordEncoder passwordEncoder;
    private UsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        rolRepository = mock(RolRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        usuarioService = new UsuarioService(
                usuarioRepository,
                rolRepository,
                passwordEncoder);
    }

    @Test
    void reactivaUsuarioInactivoConservandoIdentificador() {
        Usuario usuario = usuario();
        usuario.setActivo(false);

        when(usuarioRepository.findById(15)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.saveAndFlush(usuario)).thenReturn(usuario);

        var resultado = usuarioService.reactivarUsuario(15);

        assertEquals(15, resultado.getIdUsuario());
        assertTrue(resultado.getActivo());
        assertEquals(15, usuario.getIdUsuario());
        verify(usuarioRepository).saveAndFlush(usuario);
        verify(usuarioRepository, never()).delete(any());
        verify(usuarioRepository, never()).deleteById(any());
    }

    @Test
    void rechazaReactivacionDeUsuarioYaActivo() {
        Usuario usuario = usuario();
        usuario.setActivo(true);

        when(usuarioRepository.findById(15)).thenReturn(Optional.of(usuario));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> usuarioService.reactivarUsuario(15));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(usuarioRepository, never()).saveAndFlush(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ESTUDIANTE",
            "PROFESOR",
            "ADMINISTRADOR"
    })
    void cambiaEntreRolesPermitidos(String nombreRol) {
        Usuario usuario = usuario();
        Rol rol = rol(nombreRol);

        when(usuarioRepository.findById(15)).thenReturn(Optional.of(usuario));
        when(rolRepository.findByNombre(nombreRol)).thenReturn(Optional.of(rol));
        when(usuarioRepository.saveAndFlush(usuario)).thenReturn(usuario);

        CambiarRolDTO dto = new CambiarRolDTO();
        dto.setRol(nombreRol);

        var resultado = usuarioService.cambiarRol(15, dto);

        assertEquals(15, resultado.getIdUsuario());
        assertEquals(nombreRol, resultado.getRol());
        assertEquals(15, usuario.getIdUsuario());
        assertEquals(rol, usuario.getRol());
        verify(usuarioRepository).saveAndFlush(usuario);
    }

    @Test
    void rechazaRolInvalido() {
        Usuario usuario = usuario();

        when(usuarioRepository.findById(15)).thenReturn(Optional.of(usuario));

        CambiarRolDTO dto = new CambiarRolDTO();
        dto.setRol("INVITADO");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> usuarioService.cambiarRol(15, dto));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(rolRepository, never()).findByNombre(any());
        verify(usuarioRepository, never()).saveAndFlush(any());
    }

    @Test
    void registroRechazaRunDeUsuarioInactivo() {
        RegistroUsuarioDTO dto = registroValido();
        when(usuarioRepository.existsByRun("12345678-5")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> usuarioService.registrarUsuario(dto));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertFalse(usuarioRepository.existsByCorreoIgnoreCase("persona@example.com"));
        verify(usuarioRepository, never()).saveAndFlush(any());
    }

    @Test
    void registroRechazaCorreoDeUsuarioInactivo() {
        RegistroUsuarioDTO dto = registroValido();
        when(usuarioRepository.existsByRun("12345678-5")).thenReturn(false);
        when(usuarioRepository.existsByCorreoIgnoreCase("persona@example.com"))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> usuarioService.registrarUsuario(dto));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(usuarioRepository, never()).saveAndFlush(any());
    }

    private Usuario usuario() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(15);
        usuario.setRun("12345678-5");
        usuario.setPrimerNombre("Persona");
        usuario.setPrimerApellido("Ejemplo");
        usuario.setCorreo("persona@example.com");
        usuario.setPasswordHash("hash");
        usuario.setRol(rol("ESTUDIANTE"));
        usuario.setActivo(true);
        return usuario;
    }

    private Rol rol(String nombre) {
        Rol rol = new Rol();
        rol.setIdRol(1);
        rol.setNombre(nombre);
        return rol;
    }

    private RegistroUsuarioDTO registroValido() {
        RegistroUsuarioDTO dto = new RegistroUsuarioDTO();
        dto.setRun("12.345.678-5");
        dto.setPrimerNombre("Persona");
        dto.setPrimerApellido("Ejemplo");
        dto.setCorreo(" Persona@Example.com ");
        dto.setPassword("Password1");
        return dto;
    }
}
