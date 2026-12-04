package com.esfocar.evaluaciones.controller;

import java.math.BigDecimal;
import java.util.List;

import com.esfocar.evaluaciones.dto.EvaluacionDtos.PerfilUsuario;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.ProgresoGeneral;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ResultadosControllerTest {

    private EvaluacionService evaluacionService;
    private UsuarioClient usuarioClient;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        evaluacionService = mock(EvaluacionService.class);
        usuarioClient = mock(UsuarioClient.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                new ResultadosController(evaluacionService, usuarioClient))
                .build();
    }

    @Test
    void administratorCanReadOnlyTheirOwnHistoryAndProgress() throws Exception {
        when(usuarioClient.validarSesion("Bearer admin"))
                .thenReturn(new PerfilUsuario(7, "ADMINISTRADOR", true));
        when(evaluacionService.historial(7)).thenReturn(List.of());
        when(evaluacionService.progreso(7))
                .thenReturn(new ProgresoGeneral(
                        new BigDecimal("80.00"),
                        new BigDecimal("90.00"),
                        new BigDecimal("70.00"),
                        2,
                        1));

        mockMvc.perform(get("/api/resultados/historial")
                        .header("Authorization", "Bearer admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/resultados/progreso")
                        .header("Authorization", "Bearer admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluacionesFinalizadas").value(2));

        verify(evaluacionService).historial(7);
        verify(evaluacionService).progreso(7);
    }
}
