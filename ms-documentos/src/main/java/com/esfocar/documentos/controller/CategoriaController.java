
package com.esfocar.documentos.controller;

import com.esfocar.documentos.dto.CategoriaDTO;
import com.esfocar.documentos.dto.CrearCategoriaDTO;
import com.esfocar.documentos.dto.ActualizarCategoriaDTO;

import com.esfocar.documentos.service.CategoriaService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categorias")
@RequiredArgsConstructor
public class CategoriaController {

    private final CategoriaService categoriaService;

    // ==========================================
    // LISTAR CATEGORIAS ACTIVAS
    // ==========================================

    @GetMapping
    public ResponseEntity<List<CategoriaDTO>> listarCategorias() {

        // Obtener categorias activas
        return ResponseEntity.ok(
                categoriaService.listarCategorias());
    }

    // ==========================================
    // BUSCAR CATEGORIA POR ID
    // ==========================================

    @GetMapping("/{id}")
    public ResponseEntity<CategoriaDTO> buscarCategoria(
            @PathVariable("id") Integer id) {

        // Buscar categoria por su ID
        return ResponseEntity.ok(
                categoriaService.buscarCategoriaPorId(id));
    }

    // ==========================================
    // REGISTRAR NUEVA CATEGORIA
    // ==========================================

    @PostMapping
    public ResponseEntity<CategoriaDTO> registrarCategoria(
            @Valid @RequestBody CrearCategoriaDTO dto) {

        // Registrar nueva categoria
        CategoriaDTO categoria =
                categoriaService.registrarCategoria(dto);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(categoria);
    }

    // ==========================================
    // ACTUALIZAR CATEGORIA
    // ==========================================

    @PutMapping("/{id}")
    public ResponseEntity<CategoriaDTO> actualizarCategoria(
            @PathVariable("id") Integer id,
            @Valid @RequestBody ActualizarCategoriaDTO dto) {

        // Actualizar categoria existente
        CategoriaDTO categoria =
                categoriaService.actualizarCategoria(id, dto);

        return ResponseEntity.ok(categoria);
    }

    // ==========================================
    // DESACTIVAR CATEGORIA
    // ELIMINACION LOGICA
    // ==========================================

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivarCategoria(
            @PathVariable("id") Integer id) {

        // Desactivar categoria sin eliminarla
        categoriaService.desactivarCategoria(id);

        return ResponseEntity.noContent().build();
    }
}
