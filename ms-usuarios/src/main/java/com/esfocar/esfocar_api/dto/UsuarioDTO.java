
package com.esfocar.esfocar_api.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
public class UsuarioDTO {

    private Integer idUsuario;
    private String run;
    private String primerNombre;
    private String segundoNombre;
    private String primerApellido;
    private String segundoApellido;
    private String correo;
    private String telefono;
    private LocalDate fechaNacimiento;
    private String direccion;
    private String fotoPerfilUrl;
    private String rol;
    private Boolean activo;
    private OffsetDateTime fechaRegistro;
    private OffsetDateTime fechaActualizacion;
}
