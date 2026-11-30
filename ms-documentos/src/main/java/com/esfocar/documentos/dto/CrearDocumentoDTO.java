
package com.esfocar.documentos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class CrearDocumentoDTO {

    @NotBlank(message = "El titulo es obligatorio")
    @Size(max = 255, message = "El titulo no puede superar los 255 caracteres")
    private String titulo;

    private String descripcion;

    @NotBlank(message = "La URL es obligatoria")
    private String url;

    @NotNull(message = "La categoria es obligatoria")
    private Integer idCategoria;

    @NotNull(message = "El usuario creador es obligatorio")
    private Integer idUsuarioCreador;
}
