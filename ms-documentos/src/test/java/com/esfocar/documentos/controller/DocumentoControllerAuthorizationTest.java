package com.esfocar.documentos.controller;

import com.esfocar.documentos.service.DocumentoService;
import com.esfocar.documentos.service.SupabaseStorageService;
import com.esfocar.documentos.service.UsuarioClient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DocumentoControllerAuthorizationTest {

    private static final String ADMIN_TOKEN = "Bearer jwt-admin";
    private static final String PDF_URL =
            "https://proyecto.supabase.co/storage/v1/object/public/documentos-esfocar/uuid.pdf";

    private DocumentoService documentoService;
    private UsuarioClient usuarioClient;
    private SupabaseStorageService supabaseStorageService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        documentoService = mock(DocumentoService.class);
        usuarioClient = mock(UsuarioClient.class);
        supabaseStorageService = mock(SupabaseStorageService.class);
        DocumentoController controller = new DocumentoController(
                documentoService,
                usuarioClient,
                supabaseStorageService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void administratorCanUploadPdfAndReceivesCreatedResponse() throws Exception {
        when(supabaseStorageService.subirPdf(any()))
                .thenReturn(PDF_URL);

        mockMvc.perform(multipart("/api/documentos/subir-pdf")
                        .file(new MockMultipartFile(
                                "archivo",
                                "documento.pdf",
                                "application/pdf",
                                "%PDF-1.7".getBytes()))
                        .header("Authorization", ADMIN_TOKEN))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url").value(PDF_URL));

        verify(usuarioClient).validarAdministrador(ADMIN_TOKEN);
        verify(supabaseStorageService).subirPdf(any());
    }

    @Test
    void rejectsStudentAndDoesNotUpload() throws Exception {
        doThrow(new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Se requiere el rol ADMINISTRADOR"))
                .when(usuarioClient).validarAdministrador("Bearer jwt-estudiante");

        mockMvc.perform(multipart("/api/documentos/subir-pdf")
                        .file(new MockMultipartFile(
                                "archivo",
                                "documento.pdf",
                                "application/pdf",
                                "%PDF-1.7".getBytes()))
                        .header("Authorization", "Bearer jwt-estudiante"))
                .andExpect(status().isForbidden());

        verify(supabaseStorageService, never()).subirPdf(any());
    }

    @Test
    void rejectsUploadWithoutJwt() throws Exception {
        doThrow(new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Se requiere una sesion valida"))
                .when(usuarioClient).validarAdministrador(null);

        mockMvc.perform(multipart("/api/documentos/subir-pdf")
                        .file(new MockMultipartFile(
                                "archivo",
                                "documento.pdf",
                                "application/pdf",
                                "%PDF-1.7".getBytes())))
                .andExpect(status().isUnauthorized());

        verify(supabaseStorageService, never()).subirPdf(any());
    }

    @Test
    void requiresAdminJwtForCreateUpdateAndDelete() throws Exception {
        doThrow(new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Se requiere una sesion valida"))
                .when(usuarioClient).validarAdministrador(null);

        mockMvc.perform(post("/api/documentos")
                        .contentType("application/json")
                        .content("""
                                {
                                  "titulo": "Documento",
                                  "url": "https://example.com/doc.pdf",
                                  "idCategoria": 1,
                                  "idUsuarioCreador": 1
                                }
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/api/documentos/1")
                        .contentType("application/json")
                        .content("""
                                {
                                  "titulo": "Documento",
                                  "url": "https://example.com/doc.pdf",
                                  "idCategoria": 1
                                }
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/documentos/1"))
                .andExpect(status().isUnauthorized());

        verify(documentoService, never()).registrarDocumento(any());
        verify(documentoService, never()).actualizarDocumento(any(), any());
        verify(documentoService, never()).desactivarDocumento(any());
    }
}
