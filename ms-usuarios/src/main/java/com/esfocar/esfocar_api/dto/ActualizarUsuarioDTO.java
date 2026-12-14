
package com.esfocar.esfocar_api.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class ActualizarUsuarioDTO {

    @NotBlank(message = "El primer nombre es obligatorio")
    @Size(max = 50)
    private String primerNombre;

    @Size(max = 50)
    private String segundoNombre;

    @NotBlank(message = "El primer apellido es obligatorio")
    @Size(max = 50)
    private String primerApellido;

    @Size(max = 50)
    private String segundoApellido;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no es valido")
    @Size(max = 254)
    private String correo;

    @Size(max = 16)
    private String telefono;

    @Past(message = "La fecha de nacimiento debe ser anterior a hoy")
    private LocalDate fechaNacimiento;

    @Size(max = 255)
    private String direccion;

    @Size(max = 2048)
    private String fotoPerfilUrl;

    @JsonAnySetter
    public void rechazarCampoDesconocido(
            String nombre,
            Object valor) {

        throw new IllegalArgumentException(
                "Campo no permitido: " + nombre);
    }
}
