package com.esfocar.evaluaciones.service;

import com.esfocar.evaluaciones.dto.EvaluacionDtos.PerfilUsuario;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UsuarioClient {

    private final RestClient restClient;

    @Autowired
    public UsuarioClient(
            @Value("${ms.usuarios.base-url}") String baseUrl,
            @Value("${ms.usuarios.internal-token}") String internalToken) {
        this(RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("X-Internal-Token", internalToken)
                .build());
    }

    UsuarioClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public PerfilUsuario validarSesion(String authorization) {
        if (authorization == null
                || !authorization.startsWith("Bearer ")
                || authorization.substring(7).isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Se requiere una sesión JWT válida");
        }

        PerfilUsuario perfil;
        try {
            perfil = restClient.get()
                    .uri("/api/usuarios/perfil")
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve()
                    .body(PerfilUsuario.class);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == HttpStatus.UNAUTHORIZED.value()) {
                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "La sesión JWT no es válida",
                        exception);
            }
            if (exception.getStatusCode().value() == HttpStatus.FORBIDDEN.value()) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "El usuario no tiene permisos para esta operación",
                        exception);
            }
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "No fue posible validar la sesión en ms-usuarios",
                    exception);
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "No fue posible conectar con ms-usuarios",
                    exception);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "ms-usuarios devolvió un perfil inválido",
                    exception);
        }

        if (perfil == null
                || perfil.idUsuario() == null
                || perfil.rol() == null
                || !Boolean.TRUE.equals(perfil.activo())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "La sesión no corresponde a un usuario activo");
        }

        if (!"ESTUDIANTE".equals(perfil.rol())
                && !"ADMINISTRADOR".equals(perfil.rol())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El rol del usuario no está autorizado");
        }
        return perfil;
    }

    public PerfilUsuario validarEstudiante(String authorization) {
        PerfilUsuario perfil = validarSesion(authorization);
        if (!"ESTUDIANTE".equals(perfil.rol())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Esta operación está disponible solo para estudiantes");
        }
        return perfil;
    }
}
