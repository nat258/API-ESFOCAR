package com.esfocar.esfocar_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CambiarRolDTO {

    @NotBlank(message = "El rol es obligatorio")
    @Pattern(
            regexp = "ESTUDIANTE|PROFESOR|ADMINISTRADOR",
            message = "El rol debe ser ESTUDIANTE, PROFESOR o ADMINISTRADOR")
    private String rol;
}
