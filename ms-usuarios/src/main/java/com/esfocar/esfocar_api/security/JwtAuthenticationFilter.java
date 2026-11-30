
package com.esfocar.esfocar_api.security;

import com.esfocar.esfocar_api.repository.UsuarioRepository;

import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        // Obtener encabezado de autenticacion
        String encabezado =
                request.getHeader("Authorization");

        // Continuar si no existe un token
        if (encabezado == null ||
                !encabezado.startsWith("Bearer ")) {

            filterChain.doFilter(request, response);
            return;
        }

        // Extraer token JWT
        String token = encabezado.substring(7); // Eliminar "Bearer " del encabezado

        try {

            // Validar token y obtener ID, si el token es invalido, se lanzara una excepcion y se limpiara la autenticacion
            Integer idUsuario =
                    jwtService.obtenerIdUsuario(token);

            // Buscar usuario y verificar que siga activo, si el usuario no existe o no esta activo, no se registrara la autenticacion
            usuarioRepository.findById(idUsuario)
                    .filter(usuario ->
                            Boolean.TRUE.equals(
                                    usuario.getActivo()))
                    .ifPresent(usuario -> {

                        // Obtener rol actual desde Neon, si el rol del usuario ha cambiado desde que se emitio el token, se registrara el rol actual en lugar del rol del token
                        String rol =
                                usuario.getRol().getNombre();

                        // Asignar permisos, creando una lista de autoridades (roles) para el usuario autenticado, utilizando el rol actual del usuario obtenido desde la base de datos.
                        var autoridades = List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_" + rol));

                        // Crear autenticacion, creando un objeto de autenticacion de Spring Security (UsernamePasswordAuthenticationToken) que contiene el identificador del usuario, sin credenciales (null) y la lista de autoridades (roles) obtenida anteriormente.
                        var autenticacion =
                                new UsernamePasswordAuthenticationToken(
                                        idUsuario.toString(),
                                        null,
                                        autoridades);

                        // Registrar usuario autenticado, almacenando el objeto de autenticacion en el contexto de seguridad de Spring Security (SecurityContextHolder), lo que permite que la aplicación reconozca al usuario como autenticado durante la solicitud actual.
                        SecurityContextHolder.getContext()
                                .setAuthentication(autenticacion);
                    });

        } catch (JwtException | IllegalArgumentException e) {

            // Limpiar autenticacion si el token es invalido, eliminando cualquier autenticación previamente establecida en el contexto de seguridad de Spring Security (SecurityContextHolder) si ocurre una excepción al validar el token JWT, lo que garantiza que no se considere al usuario como autenticado en caso de un token inválido.
            SecurityContextHolder.clearContext();
        }

        // Continuar procesamiento de la solicitud, permitiendo que la solicitud HTTP continúe su procesamiento a través de la cadena de filtros (filterChain) después de haber manejado la autenticación del token JWT. Esto asegura que la solicitud llegue a su destino final, ya sea un controlador o un recurso protegido, con la información de autenticación establecida en el contexto de seguridad si el token era válido.
        filterChain.doFilter(request, response);
    }
}
