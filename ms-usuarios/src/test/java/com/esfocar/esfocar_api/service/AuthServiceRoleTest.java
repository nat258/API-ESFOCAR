package com.esfocar.esfocar_api.service;

import com.esfocar.esfocar_api.dto.LoginDTO;
import com.esfocar.esfocar_api.entity.Rol;
import com.esfocar.esfocar_api.entity.Usuario;
import com.esfocar.esfocar_api.repository.UsuarioRepository;
import com.esfocar.esfocar_api.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceRoleTest {

    private static final String SECRET =
            "c2VjcmV0LWRlLXBydWViYS1leHBlcmltZW50YWwtMzItYmFzZTY0";

    private UsuarioRepository usuarioRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", SECRET);
        ReflectionTestUtils.setField(jwtService, "expiration", 3600000L);

        authService = new AuthService(
                usuarioRepository,
                new UsuarioService(
                        usuarioRepository,
                        mock(com.esfocar.esfocar_api.repository.RolRepository.class),
                        passwordEncoder),
                passwordEncoder,
                jwtService);
    }

    @Test
    void siguienteLoginGeneraJwtConRolActualizado() {
        Usuario usuario = usuario();
        usuario.setRol(rol("ADMINISTRADOR"));

        LoginDTO dto = new LoginDTO();
        dto.setCorreo("persona@example.com");
        dto.setPassword("Password1");

        when(usuarioRepository.findByCorreoIgnoreCase("persona@example.com"))
                .thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("Password1", "hash")).thenReturn(true);

        var respuesta = authService.iniciarSesion(dto);

        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(
                        Decoders.BASE64.decode(SECRET)))
                .build()
                .parseSignedClaims(respuesta.getToken())
                .getPayload();

        assertEquals("ADMINISTRADOR", claims.get("rol"));
        assertEquals("ADMINISTRADOR", respuesta.getUsuario().getRol());
    }

    private Usuario usuario() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(15);
        usuario.setRun("12345678-5");
        usuario.setPrimerNombre("Persona");
        usuario.setPrimerApellido("Ejemplo");
        usuario.setCorreo("persona@example.com");
        usuario.setPasswordHash("hash");
        usuario.setActivo(true);
        return usuario;
    }

    private Rol rol(String nombre) {
        Rol rol = new Rol();
        rol.setNombre(nombre);
        return rol;
    }
}
