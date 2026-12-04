package com.esfocar.evaluaciones.controller;

import java.time.OffsetDateTime;
import java.util.List;

import com.esfocar.evaluaciones.dto.EvaluacionDtos.EnsayoResumen;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.InicioSimulacro;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.IntentoResumen;
import com.esfocar.evaluaciones.dto.EvaluacionDtos.PerfilUsuario;
import com.esfocar.evaluaciones.service.EvaluacionService;
import com.esfocar.evaluaciones.service.UsuarioClient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EnsayoControllerTest {

    private EvaluacionService evaluacionService;
    private UsuarioClient usuarioClient;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        evaluacionService = mock(EvaluacionService.class);
        usuarioClient = mock(UsuarioClient.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                new EnsayoController(evaluacionService, usuarioClient))
                .build();
    }

    @Test
    void startsAttemptForAuthenticatedProfileAndNotForClientSuppliedIdentity() throws Exception {
        when(usuarioClient.validarSesion("Bearer estudiante"))
                .thenReturn(new PerfilUsuario(42, "ESTUDIANTE", true));
        when(evaluacionService.iniciarSimulacro(5, 42))
                .thenReturn(new InicioSimulacro(
                        new IntentoResumen(
                                100,
                                5,
                                "Educación vial básica",
                                "SIMULACRO",
                                OffsetDateTime.parse("2026-12-03T10:00:00-03:00"),
                                null,
                                "EN_PROGRESO",
                                false),
                        true));

        mockMvc.perform(post("/api/ensayos/5/intentos")
                        .header("Authorization", "Bearer estudiante"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idIntento").value(100))
                .andExpect(jsonPath("$.estado").value("EN_PROGRESO"));

        verify(evaluacionService).iniciarSimulacro(5, 42);
    }

    @Test
    void rejectsMissingJwtBeforeCreatingAttempt() throws Exception {
        doThrow(new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Se requiere una sesión JWT válida"))
                .when(usuarioClient).validarSesion(null);

        mockMvc.perform(post("/api/ensayos/5/intentos"))
                .andExpect(status().isUnauthorized());

        verify(evaluacionService, never()).iniciarSimulacro(5, 42);
    }

    @Test
    void essayListIsBuiltFromPublishedSimulations() throws Exception {
        when(usuarioClient.validarSesion("Bearer estudiante"))
                .thenReturn(new PerfilUsuario(42, "ESTUDIANTE", true));
        when(evaluacionService.listarEnsayos())
                .thenReturn(List.of(new EnsayoResumen(
                        5,
                        "Educación vial básica",
                        "Descripción",
                        15,
                        5,
                        "SIMULACRO")));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/ensayos")
                        .header("Authorization", "Bearer estudiante"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].totalPreguntas").value(5));

        verify(evaluacionService).listarEnsayos();
    }

    @Test
    void retrievesTheStudentsInProgressAttemptByEssayId() throws Exception {
        when(usuarioClient.validarSesion("Bearer estudiante"))
                .thenReturn(new PerfilUsuario(42, "ESTUDIANTE", true));
        when(evaluacionService.obtenerIntentoEnProgreso(5, 42))
                .thenReturn(new IntentoResumen(
                        100,
                        5,
                        "Educación vial básica",
                        "SIMULACRO",
                        OffsetDateTime.parse("2026-12-03T10:00:00-03:00"),
                        null,
                        "EN_PROGRESO",
                        false));

        mockMvc.perform(get("/api/ensayos/5/intento-en-progreso")
                        .header("Authorization", "Bearer estudiante"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idIntento").value(100))
                .andExpect(jsonPath("$.idEnsayo").value(5));

        verify(evaluacionService).obtenerIntentoEnProgreso(5, 42);
    }

    @Test
    void reusesAnAdministratorsOwnInProgressAttempt() throws Exception {
        when(usuarioClient.validarSesion("Bearer admin"))
                .thenReturn(new PerfilUsuario(7, "ADMINISTRADOR", true));
        when(evaluacionService.iniciarSimulacro(5, 7))
                .thenReturn(new InicioSimulacro(
                        new IntentoResumen(
                                101,
                                5,
                                "Educación vial básica",
                                "SIMULACRO",
                                OffsetDateTime.parse("2026-12-03T10:00:00-03:00"),
                                null,
                                "EN_PROGRESO",
                                false),
                        false));

        mockMvc.perform(post("/api/ensayos/5/intentos")
                        .header("Authorization", "Bearer admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idIntento").value(101));

        verify(evaluacionService).iniciarSimulacro(5, 7);
    }
}
