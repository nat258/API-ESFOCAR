
package com.esfocar.documentos.controller;

import com.esfocar.documentos.dto.DocumentoDTO;
import com.esfocar.documentos.dto.CrearDocumentoDTO;
import com.esfocar.documentos.dto.ActualizarDocumentoDTO;
import com.esfocar.documentos.dto.UrlDocumentoDTO;

import com.esfocar.documentos.service.DocumentoService;
import com.esfocar.documentos.service.SupabaseStorageService;
import com.esfocar.documentos.service.UsuarioClient;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@RestController
@RequestMapping("/api/documentos")
@RequiredArgsConstructor
public class DocumentoController {

    private static final Logger log =
            LoggerFactory.getLogger(DocumentoController.class);

    private final DocumentoService documentoService;
    private final UsuarioClient usuarioClient;
    private final SupabaseStorageService supabaseStorageService;

    // ==========================================
    // LISTAR DOCUMENTOS ACTIVOS
    // ==========================================

    @GetMapping
    public ResponseEntity<List<DocumentoDTO>> listarDocumentos() {

        // Obtener documentos activos
        return ResponseEntity.ok(
                documentoService.listarDocumentos());
    }

    // ==========================================
    // BUSCAR DOCUMENTO POR ID
    // ==========================================

    @GetMapping("/{id}")
    public ResponseEntity<DocumentoDTO> buscarDocumento(
            @PathVariable("id") Integer id) {

        // Buscar documento por su ID
        return ResponseEntity.ok(
                documentoService.buscarDocumentoPorId(id));
    }

    // ==========================================
    // REGISTRAR NUEVO DOCUMENTO
    // ==========================================

    @PostMapping
    public ResponseEntity<DocumentoDTO> registrarDocumento(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @Valid @RequestBody CrearDocumentoDTO dto) {

        usuarioClient.validarProfesorOAdministrador(authorization);

        // Registrar nuevo documento
        DocumentoDTO documento =
                documentoService.registrarDocumento(dto);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documento);
    }

    @PostMapping(
            path = "/subir-pdf",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UrlDocumentoDTO> subirPdf(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @RequestParam("archivo") MultipartFile archivo) {

        log.info(
                "Solicitud de subida de PDF recibida; tamañoBytes={}",
                archivo.getSize());

        try {
            usuarioClient.validarProfesorOAdministrador(authorization);
        } catch (ResponseStatusException exception) {
            log.warn(
                    "Validación de administrador rechazada; HTTP {}",
                    exception.getStatusCode().value());
            throw exception;
        }

        log.info("Validación de administrador exitosa");
        String url = supabaseStorageService.subirPdf(archivo);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new UrlDocumentoDTO(url));
    }

    // ==========================================
    // ACTUALIZAR DOCUMENTO
    // ==========================================

    @PutMapping("/{id}")
    public ResponseEntity<DocumentoDTO> actualizarDocumento(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @PathVariable("id") Integer id,
            @Valid @RequestBody ActualizarDocumentoDTO dto) {

        usuarioClient.validarAdministrador(authorization);

        // Actualizar documento existente
        DocumentoDTO documento =
                documentoService.actualizarDocumento(id, dto);

        return ResponseEntity.ok(documento);
    }

    // ==========================================
    // DESACTIVAR DOCUMENTO
    // ELIMINACION LOGICA
    // ==========================================

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivarDocumento(
            @RequestHeader(value = "Authorization", required = false)
            String authorization,
            @PathVariable("id") Integer id) {

        usuarioClient.validarAdministrador(authorization);

        // Desactivar documento sin eliminarlo
        documentoService.desactivarDocumento(id);

        return ResponseEntity.noContent().build();
    }
}
