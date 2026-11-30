
package com.esfocar.documentos.dto;

import java.time.OffsetDateTime;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class DocumentoDTO {

    private Integer idDocumento;
    private String titulo;
    private String descripcion;
    private String url;
    private Integer idCategoria;
    private String nombreCategoria;
    private Integer idUsuarioCreador;
    private OffsetDateTime fechaSubida;
    private OffsetDateTime fechaActualizacion;
    private Boolean activo;
}
