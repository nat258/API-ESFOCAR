
package com.esfocar.documentos.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UsuarioClient {
    static final String TOKEN_HEADER = "X-Internal-Token";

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
                "No fue posible validar el usuario creador en ms-usuarios",
                cause);
    }
}
