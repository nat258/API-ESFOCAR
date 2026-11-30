package com.esfocar.esfocar_api.service;

import com.esfocar.esfocar_api.dto.LoginDTO;
import com.esfocar.esfocar_api.dto.LoginResponseDTO;
import com.esfocar.esfocar_api.entity.Usuario;
import com.esfocar.esfocar_api.repository.UsuarioRepository;
import com.esfocar.esfocar_api.security.JwtService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.Locale;
import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

  
    // INICIAR SESION

    @Transactional(readOnly = true)
    public LoginResponseDTO iniciarSesion(LoginDTO dto) {

        // Normalizar correo
        String correo = dto.getCorreo()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Verificar limite de BCrypt
        if (dto.getPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw credencialesInvalidas();
        }

        // Buscar usuario en la base de datos
        Usuario usuario = usuarioRepository
                .findByCorreoIgnoreCase(correo)
                .orElseThrow(this::credencialesInvalidas);

        // Verificar que el usuario este activo
        if (!Boolean.TRUE.equals(usuario.getActivo())) {

            throw credencialesInvalidas();
        }

        // Verificar contrasena con BCrypt
        if (!passwordEncoder.matches(
                dto.getPassword(),
                usuario.getPasswordHash())) {

            throw credencialesInvalidas();
        }

        // Generar token JWT
        String token = jwtService.generarToken(usuario);

        // Retornar token y datos del usuario
        return new LoginResponseDTO(
                token,
                "Bearer",
                usuarioService.convertirADTO(usuario));
    }

    // MANEJAR CREDENCIALES INVALIDAS
    

    private ResponseStatusException credencialesInvalidas() {

        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Credenciales incorrectas");
    }
}
