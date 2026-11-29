
package com.esfocar.esfocar_api.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class RegistroUsuarioDTO {

    @NotBlank(message = "El RUN es obligatorio")
    @Size(max = 12)
    private String run;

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

    @NotBlank(message = "La contrasena es obligatoria")
    @Size(min = 8, max = 72,
          message = "La contrasena debe tener entre 8 y 72 caracteres")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9]).+$",
        message = "Debe contener mayusculas, minusculas y numeros"
    )
    private String password;

    @Size(max = 16)
    private String telefono;

    @Past(message = "La fecha de nacimiento debe ser anterior a hoy")
    private LocalDate fechaNacimiento;

    @Size(max = 255)
    private String direccion;
}
