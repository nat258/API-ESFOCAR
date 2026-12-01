package com.esfocar.documentos.service;

import com.esfocar.documentos.dto.CrearDocumentoDTO;
import com.esfocar.documentos.entity.Categoria;
import com.esfocar.documentos.repository.CategoriaRepository;
import com.esfocar.documentos.repository.DocumentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DocumentoServiceUsuarioValidationTest {

    private DocumentoRepository documentoRepository;
    private CategoriaRepository categoriaRepository;
    private UsuarioClient usuarioClient;
    private DocumentoService documentoService;

    @BeforeEach
    void setUp() {
        documentoRepository = mock(DocumentoRepository.class);
        categoriaRepository = mock(CategoriaRepository.class);
        usuarioClient = mock(UsuarioClient.class);
        documentoService = new DocumentoService(
                documentoRepository,
                categoriaRepository,
                usuarioClient);

        when(categoriaRepository.findById(1))
                .thenReturn(Optional.of(new Categoria()));
    }

    @Test
    void doesNotSaveDocumentWhenUserDoesNotExistOrIsInactive() {
        doThrow(new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Usuario creador no encontrado o inactivo"))
                .when(usuarioClient).validarUsuarioActivo(999);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> documentoService.registrarDocumento(documentoValido()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(documentoRepository, never()).saveAndFlush(any());
    }

    @Test
    void doesNotSaveDocumentWhenUsersServiceIsUnavailable() {
        doThrow(new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "No fue posible validar el usuario creador en ms-usuarios"))
                .when(usuarioClient).validarUsuarioActivo(999);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> documentoService.registrarDocumento(documentoValido()));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        verify(documentoRepository, never()).saveAndFlush(any());
    }

    private CrearDocumentoDTO documentoValido() {
        CrearDocumentoDTO dto = new CrearDocumentoDTO();
        dto.setTitulo("Documento de prueba");
        dto.setUrl("https://example.com/prueba.pdf");
        dto.setIdCategoria(1);
        dto.setIdUsuarioCreador(999);
        return dto;
    }
}
