
package com.esfocar.documentos.controller;

import com.esfocar.documentos.dto.DocumentoDTO;
import com.esfocar.documentos.dto.CrearDocumentoDTO;
import com.esfocar.documentos.dto.ActualizarDocumentoDTO;

import com.esfocar.documentos.service.DocumentoService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/documentos")
@RequiredArgsConstructor
public class DocumentoController {

    private final DocumentoService documentoService;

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
            @Valid @RequestBody CrearDocumentoDTO dto) {

        // Registrar nuevo documento
        DocumentoDTO documento =
                documentoService.registrarDocumento(dto);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documento);
    }

    // ==========================================
    // ACTUALIZAR DOCUMENTO
    // ==========================================

    @PutMapping("/{id}")
    public ResponseEntity<DocumentoDTO> actualizarDocumento(
            @PathVariable("id") Integer id,
            @Valid @RequestBody ActualizarDocumentoDTO dto) {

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
            @PathVariable("id") Integer id) {

        // Desactivar documento sin eliminarlo
        documentoService.desactivarDocumento(id);

        return ResponseEntity.noContent().build();
    }
}
