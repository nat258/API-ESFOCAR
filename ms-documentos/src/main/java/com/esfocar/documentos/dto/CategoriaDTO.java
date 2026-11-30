
package com.esfocar.documentos.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class CategoriaDTO {

    private Integer idCategoria;
    private String nombre;
    private String descripcion;
    private Boolean activo;
}
