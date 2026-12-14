package com.esfocar.esfocar_api.controller;

import com.esfocar.esfocar_api.dto.UsuarioDTO;
import com.esfocar.esfocar_api.repository.UsuarioRepository;
import com.esfocar.esfocar_api.security.JwtAuthenticationFilter;
import com.esfocar.esfocar_api.security.JwtService;
import com.esfocar.esfocar_api.security.SecurityConfig;
import com.esfocar.esfocar_api.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class UsuarioAdministrationSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService usuarioService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @Test
    void administradorPuedeCambiarRol() throws Exception {
        UsuarioDTO usuario = usuarioDto("PROFESOR");
        when(usuarioService.cambiarRol(eq(15), any()))
                .thenReturn(usuario);

        mockMvc.perform(put("/api/usuarios/15/rol")
                        .with(user("admin").roles("ADMINISTRADOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rol":"PROFESOR"}
                                """))
                .andExpect(status().isOk());

        verify(usuarioService).cambiarRol(eq(15), any());
    }

    @Test
    void administradorPuedeReactivarUsuario() throws Exception {
        UsuarioDTO usuario = usuarioDto("ESTUDIANTE");
        usuario.setActivo(true);
        when(usuarioService.reactivarUsuario(15)).thenReturn(usuario);

        mockMvc.perform(put("/api/usuarios/15/reactivacion")
                        .with(user("admin").roles("ADMINISTRADOR")))
                .andExpect(status().isOk());

        verify(usuarioService).reactivarUsuario(15);
    }

    @Test
    void estudianteNoPuedeCambiarRol() throws Exception {
        mockMvc.perform(put("/api/usuarios/15/rol")
                        .with(user("estudiante").roles("ESTUDIANTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rol":"PROFESOR"}
                                """))
                .andExpect(status().isForbidden());

        verify(usuarioService, never()).cambiarRol(any(), any());
    }

    @Test
    void profesorNoPuedeCambiarRol() throws Exception {
        mockMvc.perform(put("/api/usuarios/15/rol")
                        .with(user("profesor").roles("PROFESOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rol":"ADMINISTRADOR"}
                                """))
                .andExpect(status().isForbidden());

        verify(usuarioService, never()).cambiarRol(any(), any());
    }

    @Test
    void profesorNoPuedeReactivarUsuario() throws Exception {
        mockMvc.perform(put("/api/usuarios/15/reactivacion")
                        .with(user("profesor").roles("PROFESOR")))
                .andExpect(status().isForbidden());

        verify(usuarioService, never()).reactivarUsuario(any());
    }

    @Test
    void estudianteNoPuedeEnviarRolDesdePerfil() throws Exception {
        mockMvc.perform(put("/api/usuarios/perfil")
                        .with(user("15").roles("ESTUDIANTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "primerNombre":"Persona",
                                  "primerApellido":"Ejemplo",
                                  "correo":"persona@example.com",
                                  "rol":"ADMINISTRADOR"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(usuarioService, never()).actualizarUsuario(any(), any());
    }

    private UsuarioDTO usuarioDto(String rol) {
        UsuarioDTO usuario = new UsuarioDTO();
        usuario.setIdUsuario(15);
        usuario.setRol(rol);
        usuario.setActivo(false);
        return usuario;
    }
}
