package com.esfocar.evaluaciones.controller;

import java.time.OffsetDateTime;

import com.esfocar.evaluaciones.dto.EvaluacionDtos.IntentoResumen;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.PerfilUsuario;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.RespuestaCorregida;
import com.esfocar.evaluaciones.exception.GlobalExceptionHandler;
import com.esfocar.evaluaciones.service.EvaluacionService;
import com.esfocar.evaluaciones.service.UsuarioClient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class IntentoControllerTest {

    private EvaluacionService evaluacionService;
    private UsuarioClient usuarioClient;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        evaluacionService = mock(EvaluacionService.class);
        usuarioClient = mock(UsuarioClient.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new IntentoController(evaluacionService, usuarioClient))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void administratorCanReadTheirOwnAttempt() throws Exception {
        when(usuarioClient.validarSesion("Bearer admin"))
                .thenReturn(new PerfilUsuario(7, "ADMINISTRADOR", true));
        when(evaluacionService.obtenerIntento(100, 7))
                .thenReturn(new IntentoResumen(
                        100,
                        5,
                        "Ensayo",
                        "SIMULACRO",
                        OffsetDateTime.parse("2026-12-03T10:00:00-03:00"),
                        null,
                        "EN_PROGRESO",
                        false));

        mockMvc.perform(get("/api/intentos/100")
                        .header("Authorization", "Bearer admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idIntento").value(100));

        verify(evaluacionService).obtenerIntento(100, 7);
    }

    @Test
    void administratorCannotReadAnAttemptOwnedByAnotherUser() throws Exception {
        when(usuarioClient.validarSesion("Bearer admin"))
                .thenReturn(new PerfilUsuario(7, "ADMINISTRADOR", true));
        when(evaluacionService.obtenerIntento(100, 7))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Intento no encontrado"));

        mockMvc.perform(get("/api/intentos/100")
                        .header("Authorization", "Bearer admin"))
                .andExpect(status().isNotFound());

        verify(evaluacionService).obtenerIntento(100, 7);
    }

    @Test
    void administratorCanAnswerTheirOwnAttempt() throws Exception {
        when(usuarioClient.validarSesion("Bearer admin"))
                .thenReturn(new PerfilUsuario(7, "ADMINISTRADOR", true));
        when(evaluacionService.registrarRespuesta(100, 7, 10, 40))
                .thenReturn(new RespuestaCorregida(
                        10,
                        40,
                        true,
                        40,
                        "Correcta",
                        "Explicación",
                        1,
                        5));

        mockMvc.perform(post("/api/intentos/100/respuestas")
                        .header("Authorization", "Bearer admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idPregunta": 10,
                                  "idAlternativa": 40
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.esCorrecta").value(true));

        verify(evaluacionService).registrarRespuesta(100, 7, 10, 40);
    }
}
