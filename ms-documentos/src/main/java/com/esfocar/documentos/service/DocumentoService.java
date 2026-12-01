
package com.esfocar.documentos.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.esfocar.documentos.dto.DocumentoDTO;
import com.esfocar.documentos.dto.CrearDocumentoDTO;
import com.esfocar.documentos.dto.ActualizarDocumentoDTO;

import com.esfocar.documentos.entity.Categoria;
import com.esfocar.documentos.entity.Documento;

import com.esfocar.documentos.repository.CategoriaRepository;
import com.esfocar.documentos.repository.DocumentoRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DocumentoService {

    private final DocumentoRepository documentoRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioClient usuarioClient;

    @PersistenceContext
    private EntityManager entityManager;

    // ==========================================
    // LISTAR DOCUMENTOS ACTIVOS
    // ==========================================

    @Transactional(readOnly = true)
    public List<DocumentoDTO> listarDocumentos() {

        // Obtener documentos activos y convertirlos a DTO
        return documentoRepository.findAll()
                .stream()
                .filter(documento -> Boolean.TRUE.equals(documento.getActivo()))
                .map(this::convertirADTO)
                .toList();
    }

    // ==========================================
    // BUSCAR DOCUMENTO POR ID
    // ==========================================

    @Transactional(readOnly = true)
    public DocumentoDTO buscarDocumentoPorId(Integer id) {

        // Buscar documento activo
        Documento documento = obtenerDocumentoActivo(id);

        return convertirADTO(documento);
    }

    // ==========================================
    // REGISTRAR NUEVO DOCUMENTO
    // ==========================================

    @Transactional
    public DocumentoDTO registrarDocumento(CrearDocumentoDTO dto) {

        // Verificar que la categoria exista
        Categoria categoria = categoriaRepository
                .findById(dto.getIdCategoria())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Categoria no encontrada"));

        usuarioClient.validarUsuarioActivo(dto.getIdUsuarioCreador());

        // Crear entidad Documento
        Documento documento = new Documento();

        documento.setTitulo(dto.getTitulo().trim());
        documento.setDescripcion(dto.getDescripcion());
        documento.setUrl(dto.getUrl().trim());
        documento.setCategoria(categoria);
        documento.setIdUsuarioCreador(dto.getIdUsuarioCreador());
        documento.setActivo(true);

        // Guardar documento en Neon
        Documento guardado =
                documentoRepository.saveAndFlush(documento);

        // Recuperar valores generados por PostgreSQL
        entityManager.refresh(guardado);

        return convertirADTO(guardado);
    }

    // ==========================================
    // ACTUALIZAR DOCUMENTO
    // ==========================================

    @Transactional
    public DocumentoDTO actualizarDocumento(
            Integer id,
            ActualizarDocumentoDTO dto) {

        // Buscar documento activo
        Documento documento = obtenerDocumentoActivo(id);

        // Verificar que la categoria exista
        Categoria categoria = categoriaRepository
                .findById(dto.getIdCategoria())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Categoria no encontrada"));

        // Actualizar datos del documento
        documento.setTitulo(dto.getTitulo().trim());
        documento.setDescripcion(dto.getDescripcion());
        documento.setUrl(dto.getUrl().trim());
        documento.setCategoria(categoria);

        // Guardar modificaciones en Neon
        Documento actualizado =
                documentoRepository.saveAndFlush(documento);

        // Recuperar fecha de actualizacion
        entityManager.refresh(actualizado);

        return convertirADTO(actualizado);
    }

    // ==========================================
    // DESACTIVAR DOCUMENTO
    // ELIMINACION LOGICA
    // ==========================================

    @Transactional
    public void desactivarDocumento(Integer id) {

        // Buscar documento activo
        Documento documento = obtenerDocumentoActivo(id);

        // Desactivar sin eliminar el registro
        documento.setActivo(false);

        documentoRepository.save(documento);
    }

    // ==========================================
    // OBTENER DOCUMENTO ACTIVO
    // ==========================================

    private Documento obtenerDocumentoActivo(Integer id) {

        // Buscar documento por ID
        Documento documento = documentoRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Documento no encontrado"));

        // Verificar que el documento este activo
        if (!Boolean.TRUE.equals(documento.getActivo())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "El documento no se encuentra activo");
        }

        return documento;
    }

    // ==========================================
    // CONVERTIR ENTIDAD DOCUMENTO A DTO
    // ==========================================

    public DocumentoDTO convertirADTO(Documento documento) {

        // Crear DTO con los datos del documento
        DocumentoDTO dto = new DocumentoDTO();

        dto.setIdDocumento(documento.getIdDocumento());
        dto.setTitulo(documento.getTitulo());
        dto.setDescripcion(documento.getDescripcion());
        dto.setUrl(documento.getUrl());

        dto.setIdCategoria(
                documento.getCategoria().getIdCategoria());

        dto.setNombreCategoria(
                documento.getCategoria().getNombre());

        dto.setIdUsuarioCreador(documento.getIdUsuarioCreador());
        dto.setFechaSubida(documento.getFechaSubida());
        dto.setFechaActualizacion(documento.getFechaActualizacion());
        dto.setActivo(documento.getActivo());

        return dto;
    }
}
