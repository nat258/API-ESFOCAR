
package com.esfocar.documentos.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UsuarioClient {
    static final String TOKEN_HEADER = "X-Internal-Token";
    private static final Logger log =
            LoggerFactory.getLogger(UsuarioClient.class);

    private final RestClient restClient;

    @Autowired
    public UsuarioClient(
            @Value("${ms.usuarios.base-url}") String baseUrl,
            @Value("${ms.usuarios.internal-token}") String internalToken) {

        this(RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(TOKEN_HEADER, internalToken)
                .build());
    }

    // Constructor para permitir pruebas con un RestClient simulado
    UsuarioClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public void validarAdministrador(String authorization) {
        if (authorization == null
                || !authorization.startsWith("Bearer ")
                || authorization.substring(7).isBlank()) {
            throw noAutenticado(null);
        }

        PerfilUsuario perfil;
        try {
            perfil = restClient.get()
                    .uri("/api/usuarios/perfil")
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve()
                    .body(PerfilUsuario.class);
        } catch (RestClientResponseException exception) {
            log.warn(
                    "ms-usuarios respondió HTTP {} al validar el perfil",
                    exception.getStatusCode().value());
            if (exception.getStatusCode().value() == HttpStatus.UNAUTHORIZED.value()) {
                throw noAutenticado(exception);
            }
            if (exception.getStatusCode().value() == HttpStatus.FORBIDDEN.value()) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Se requiere el rol ADMINISTRADOR",
                        exception);
            }
            throw servicioNoDisponible(exception);
        } catch (ResourceAccessException exception) {
            log.error(
                    "No se pudo conectar con ms-usuarios: {}",
                    LogSanitizer.sanitizar(exception.getMessage()));
            throw servicioNoDisponible(exception);
        } catch (RestClientException exception) {
            log.error(
                    "Respuesta inválida de ms-usuarios: {}",
                    LogSanitizer.sanitizar(exception.getMessage()));
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "ms-usuarios devolvio una respuesta invalida",
                    exception);
        }

        if (perfil == null || perfil.rol() == null) {
            log.error("ms-usuarios devolvió un perfil sin rol");
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "ms-usuarios devolvio un perfil invalido");
        }

        if (!"ADMINISTRADOR".equals(perfil.rol())) {
            log.warn("Perfil rechazado para operación administrativa; rol={}", perfil.rol());
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Se requiere el rol ADMINISTRADOR");
        }

        log.info("ms-usuarios confirmó el rol ADMINISTRADOR");
    }

    public void validarUsuarioActivo(Integer idUsuario) {
        try {
            restClient.get()
                    .uri("/api/usuarios/{id}/validacion", idUsuario)
                    .retrieve()
                    .toBodilessEntity();

        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario creador no encontrado o inactivo",
                        exception);
            }

            throw servicioNoDisponible(exception);

        } catch (ResourceAccessException exception) {
            throw servicioNoDisponible(exception);
        }
    }

    private ResponseStatusException servicioNoDisponible(Exception cause) {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "No fue posible validar el usuario en ms-usuarios",
                cause);
    }

    private ResponseStatusException noAutenticado(Exception cause) {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Se requiere una sesion valida",
                cause);
    }

    private record PerfilUsuario(String rol) {
    }
}
