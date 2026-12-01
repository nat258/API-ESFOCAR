package com.esfocar.esfocar_api.controller;

import com.esfocar.esfocar_api.security.InternalServiceAuthenticationFilter;
import com.esfocar.esfocar_api.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.http.HttpStatus;

class UsuarioControllerTest {

    private static final String SERVICE_TOKEN = "test-service-token";

    private UsuarioService usuarioService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        usuarioService = mock(UsuarioService.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new UsuarioController(usuarioService))
                .addFilters(new InternalServiceAuthenticationFilter(SERVICE_TOKEN))
                .build();
    }

    @Test
    void returnsNoContentForAuthorizedActiveUser() throws Exception {
        mockMvc.perform(get("/api/usuarios/5/validacion")
                        .header(
                                InternalServiceAuthenticationFilter.TOKEN_HEADER,
                                SERVICE_TOKEN))
                .andExpect(status().isNoContent());

        verify(usuarioService).validarUsuarioActivo(5);
    }

    @Test
    void rejectsRequestWithoutServiceToken() throws Exception {
        mockMvc.perform(get("/api/usuarios/5/validacion"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(usuarioService);
    }

    @Test
    void returnsNotFoundWhenUserDoesNotExistOrIsInactive() throws Exception {
        doThrow(new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Usuario no encontrado o inactivo"))
                .when(usuarioService).validarUsuarioActivo(999);

        mockMvc.perform(get("/api/usuarios/999/validacion")
                        .header(
                                InternalServiceAuthenticationFilter.TOKEN_HEADER,
                                SERVICE_TOKEN))
                .andExpect(status().isNotFound());
    }
}
