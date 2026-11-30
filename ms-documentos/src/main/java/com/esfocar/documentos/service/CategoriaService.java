
package com.esfocar.documentos.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.esfocar.documentos.dto.CategoriaDTO;
import com.esfocar.documentos.dto.CrearCategoriaDTO;
import com.esfocar.documentos.dto.ActualizarCategoriaDTO;

import com.esfocar.documentos.entity.Categoria;

import com.esfocar.documentos.repository.CategoriaRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;

    // ==========================================
    // LISTAR CATEGORIAS ACTIVAS
    // ==========================================

    @Transactional(readOnly = true)
    public List<CategoriaDTO> listarCategorias() {

        // Obtener categorias activas y convertirlas a DTO
        return categoriaRepository.findAll()
                .stream()
                .filter(categoria -> Boolean.TRUE.equals(categoria.getActivo()))
                .map(this::convertirADTO)
                .toList();
    }

    // ==========================================
    // BUSCAR CATEGORIA POR ID
    // ==========================================

    @Transactional(readOnly = true)
    public CategoriaDTO buscarCategoriaPorId(Integer id) {

        // Buscar categoria activa
        Categoria categoria = obtenerCategoriaActiva(id);

        return convertirADTO(categoria);
    }

    // ==========================================
    // REGISTRAR NUEVA CATEGORIA
    // ==========================================

    @Transactional
    public CategoriaDTO registrarCategoria(CrearCategoriaDTO dto) {

        // Crear entidad Categoria
        Categoria categoria = new Categoria();

        categoria.setNombre(dto.getNombre().trim());
        categoria.setDescripcion(dto.getDescripcion());

        // Activar categoria al registrarla
        categoria.setActivo(true);

        // Guardar categoria en Neon
        Categoria guardada = categoriaRepository.save(categoria);

        return convertirADTO(guardada);
    }

    // ==========================================
    // ACTUALIZAR CATEGORIA
    // ==========================================

    @Transactional
    public CategoriaDTO actualizarCategoria(
            Integer id,
            ActualizarCategoriaDTO dto) {

        // Buscar categoria activa
        Categoria categoria = obtenerCategoriaActiva(id);

        // Actualizar datos de la categoria
        categoria.setNombre(dto.getNombre().trim());
        categoria.setDescripcion(dto.getDescripcion());

        // Guardar modificaciones en Neon
        Categoria actualizada = categoriaRepository.save(categoria);

        return convertirADTO(actualizada);
    }

    // ==========================================
    // DESACTIVAR CATEGORIA
    // ELIMINACION LOGICA
    // ==========================================

    @Transactional
    public void desactivarCategoria(Integer id) {

        // Buscar categoria activa
        Categoria categoria = obtenerCategoriaActiva(id);

        // Desactivar sin eliminar el registro
        categoria.setActivo(false);

        // Guardar cambio en Neon
        categoriaRepository.save(categoria);
    }

    // ==========================================
    // OBTENER CATEGORIA ACTIVA
    // ==========================================

    private Categoria obtenerCategoriaActiva(Integer id) {

        // Buscar categoria por ID
        Categoria categoria = categoriaRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Categoria no encontrada"));

        // Verificar que la categoria este activa
        if (!Boolean.TRUE.equals(categoria.getActivo())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "La categoria no se encuentra activa");
        }

        return categoria;
    }

    // ==========================================
    // CONVERTIR ENTIDAD CATEGORIA A DTO
    // ==========================================

    public CategoriaDTO convertirADTO(Categoria categoria) {

        // Crear DTO con los datos de la categoria
        CategoriaDTO dto = new CategoriaDTO();

        dto.setIdCategoria(categoria.getIdCategoria());
        dto.setNombre(categoria.getNombre());
        dto.setDescripcion(categoria.getDescripcion());
        dto.setActivo(categoria.getActivo());

        return dto;
    }
}
