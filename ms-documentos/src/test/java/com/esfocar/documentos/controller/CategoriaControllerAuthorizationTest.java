package com.esfocar.documentos.controller;

import com.esfocar.documentos.dto.CategoriaDTO;
import com.esfocar.documentos.service.CategoriaService;
import com.esfocar.documentos.service.UsuarioClient;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CategoriaControllerAuthorizationTest {

    private static final String ADMIN_TOKEN = "Bearer jwt-admin";
    private static final String STUDENT_TOKEN = "Bearer jwt-estudiante";
    private static final String CATEGORIA_JSON = """
            {
              "nombre": "Prueba",
              "descripcion": "Categoria de prueba"
            }
            """;

    private CategoriaService categoriaService;
    private UsuarioClient usuarioClient;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        categoriaService = mock(CategoriaService.class);
        usuarioClient = mock(UsuarioClient.class);
        CategoriaController controller = new CategoriaController(
                categoriaService,
                usuarioClient);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void administratorCanCreateUpdateAndDeleteCategories() throws Exception {
        mockMvc.perform(post("/api/categorias")
                        .header("Authorization", ADMIN_TOKEN)
                        .contentType("application/json")
                        .content(CATEGORIA_JSON))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/categorias/1")
                        .header("Authorization", ADMIN_TOKEN)
                        .contentType("application/json")
                        .content(CATEGORIA_JSON))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/categorias/1")
                        .header("Authorization", ADMIN_TOKEN))
                .andExpect(status().isNoContent());

        verify(usuarioClient, org.mockito.Mockito.times(3))
                .validarAdministrador(ADMIN_TOKEN);
        verify(categoriaService).registrarCategoria(any());
        verify(categoriaService).actualizarCategoria(any(), any());
        verify(categoriaService).desactivarCategoria(any());
    }

    @Test
    void rejectsStudentsForAllCategoryWrites() throws Exception {
        doThrow(new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Se requiere el rol ADMINISTRADOR"))
                .when(usuarioClient).validarAdministrador(STUDENT_TOKEN);

        mockMvc.perform(post("/api/categorias")
                        .header("Authorization", STUDENT_TOKEN)
                        .contentType("application/json")
                        .content(CATEGORIA_JSON))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/categorias/1")
                        .header("Authorization", STUDENT_TOKEN)
                        .contentType("application/json")
                        .content(CATEGORIA_JSON))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/categorias/1")
                        .header("Authorization", STUDENT_TOKEN))
                .andExpect(status().isForbidden());

        verify(categoriaService, never()).registrarCategoria(any());
        verify(categoriaService, never()).actualizarCategoria(any(), any());
        verify(categoriaService, never()).desactivarCategoria(any());
    }

    @Test
    void rejectsCategoryWritesWithoutJwt() throws Exception {
        doThrow(new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Se requiere una sesion valida"))
                .when(usuarioClient).validarAdministrador(null);

        mockMvc.perform(post("/api/categorias")
                        .contentType("application/json")
                        .content(CATEGORIA_JSON))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/api/categorias/1")
                        .contentType("application/json")
                        .content(CATEGORIA_JSON))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/categorias/1"))
                .andExpect(status().isUnauthorized());

        verify(categoriaService, never()).registrarCategoria(any());
        verify(categoriaService, never()).actualizarCategoria(any(), any());
        verify(categoriaService, never()).desactivarCategoria(any());
    }

    @Test
    void keepsGetEndpointsAvailableWithoutJwt() throws Exception {
        when(categoriaService.listarCategorias()).thenReturn(List.of());
        when(categoriaService.buscarCategoriaPorId(1))
                .thenReturn(new CategoriaDTO());

        mockMvc.perform(get("/api/categorias"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/categorias/1"))
                .andExpect(status().isOk());

        verify(usuarioClient, never()).validarAdministrador(any());
    }
}
