package com.esfocar.evaluaciones.controller;

import java.time.LocalDate;

import com.esfocar.evaluaciones.dto.EvaluacionDtos.EnsayoResumen;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.InicioTrivia;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.IntentoResumen;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.PerfilUsuario;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.TriviaHoy;
import com.esfocar.evaluaciones.service.EvaluacionService;
import com.esfocar.evaluaciones.service.UsuarioClient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TriviaControllerTest {

    private EvaluacionService evaluacionService;
    private UsuarioClient usuarioClient;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        evaluacionService = mock(EvaluacionService.class);
        usuarioClient = mock(UsuarioClient.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                new TriviaController(evaluacionService, usuarioClient))
                .build();
    }

    @Test
    void administratorCanConsultTheirDailyTrivia() throws Exception {
        LocalDate hoy = LocalDate.of(2026, 12, 3);
        when(usuarioClient.validarSesion("Bearer admin"))
                .thenReturn(new PerfilUsuario(7, "ADMINISTRADOR", true));
        when(evaluacionService.obtenerTriviaHoy(7))
                .thenReturn(new TriviaHoy(
                        hoy,
                        new EnsayoResumen(51, "Trivia diaria", "", 0, 5, "TRIVIA"),
                        null));

        mockMvc.perform(get("/api/trivia/hoy")
                        .header("Authorization", "Bearer admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fecha").value("2026-12-03"));

        verify(evaluacionService).obtenerTriviaHoy(7);
    }

    @Test
    void administratorStartsTheirOwnDailyTrivia() throws Exception {
        IntentoResumen intento = new IntentoResumen(
                80,
                51,
                "Trivia diaria",
                "TRIVIA",
                java.time.OffsetDateTime.parse("2026-12-03T10:00:00-03:00"),
                null,
                "EN_PROGRESO",
                false);
        when(usuarioClient.validarSesion("Bearer admin"))
                .thenReturn(new PerfilUsuario(7, "ADMINISTRADOR", true));
        when(evaluacionService.iniciarTriviaHoy(7))
                .thenReturn(new InicioTrivia(intento, true));

        mockMvc.perform(post("/api/trivia/hoy/iniciar")
                        .header("Authorization", "Bearer admin"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idIntento").value(80));

        verify(evaluacionService).iniciarTriviaHoy(7);
    }
}
