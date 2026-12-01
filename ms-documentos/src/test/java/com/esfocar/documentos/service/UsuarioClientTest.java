package com.esfocar.documentos.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;


class UsuarioClientTest {

    private static final String BASE_URL = "http://ms-usuarios";
    private static final String SERVICE_TOKEN = "test-service-token";

    private MockRestServiceServer server;
    private UsuarioClient usuarioClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader(UsuarioClient.TOKEN_HEADER, SERVICE_TOKEN);

        server = MockRestServiceServer.bindTo(builder).build();
        usuarioClient = new UsuarioClient(builder.build());
    }

    @Test
    void sendsServiceTokenAndAcceptsActiveUser() {
        server.expect(requestTo(BASE_URL + "/api/usuarios/5/validacion"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(UsuarioClient.TOKEN_HEADER, SERVICE_TOKEN))
                .andRespond(withNoContent());

        assertDoesNotThrow(() -> usuarioClient.validarUsuarioActivo(5));
        server.verify();
    }

    @Test
    void mapsMissingOrInactiveUserToNotFound() {
        server.expect(requestTo(BASE_URL + "/api/usuarios/999/validacion"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> usuarioClient.validarUsuarioActivo(999));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        server.verify();
    }

    @Test
    void mapsRemoteServerErrorToServiceUnavailable() {
        server.expect(requestTo(BASE_URL + "/api/usuarios/5/validacion"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> usuarioClient.validarUsuarioActivo(5));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        server.verify();
    }

    @Test
    void mapsConnectionFailureToServiceUnavailable() {
        server.expect(requestTo(BASE_URL + "/api/usuarios/5/validacion"))
                .andRespond(withException(new IOException("Connection refused")));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> usuarioClient.validarUsuarioActivo(5));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        server.verify();
    }
}
