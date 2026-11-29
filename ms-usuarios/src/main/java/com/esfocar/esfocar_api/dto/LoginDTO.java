
package com.esfocar.esfocar_api.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class LoginDTO {

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no es valido")
    @Size(max = 254)
    private String correo;

    @NotBlank(message = "La contrasena es obligatoria")
    @Size(max = 72)
    private String password;
}
