package com.esfocar.evaluaciones.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class UsuarioClientTest {

    private static final String BASE_URL = "http://ms-usuarios";
    private static final String INTERNAL_TOKEN = "token-interno-test";

    private MockRestServiceServer server;
    private UsuarioClient usuarioClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader("X-Internal-Token", INTERNAL_TOKEN);
        server = MockRestServiceServer.bindTo(builder).build();
        usuarioClient = new UsuarioClient(
                builder.build());
    }

    @Test
    void forwardsJwtAndReturnsProfileIdentityAndRole() {
        String jwt = "Bearer jwt-de-prueba";
        server.expect(requestTo(BASE_URL + "/api/usuarios/perfil"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", jwt))
                .andExpect(header("X-Internal-Token", INTERNAL_TOKEN))
                .andRespond(withSuccess(
                        """
                        {
                          "idUsuario": 12,
                          "rol": "ESTUDIANTE",
                          "activo": true,
                          "correo": "no-se-usa@example.test"
                        }
                        """,
                        MediaType.APPLICATION_JSON));

        var perfil = usuarioClient.validarSesion(jwt);

        assertEquals(12, perfil.idUsuario());
        assertEquals("ESTUDIANTE", perfil.rol());
        server.verify();
    }

    @Test
    void rejectsMissingInvalidAndExpiredJwt() {
        ResponseStatusException missing = assertThrows(
                ResponseStatusException.class,
                () -> usuarioClient.validarSesion(null));
        assertEquals(HttpStatus.UNAUTHORIZED, missing.getStatusCode());

        server.expect(requestTo(BASE_URL + "/api/usuarios/perfil"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        server.expect(requestTo(BASE_URL + "/api/usuarios/perfil"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        ResponseStatusException invalid = assertThrows(
                ResponseStatusException.class,
                () -> usuarioClient.validarSesion("Bearer inválido"));
        assertEquals(HttpStatus.UNAUTHORIZED, invalid.getStatusCode());

        ResponseStatusException expired = assertThrows(
                ResponseStatusException.class,
                () -> usuarioClient.validarSesion("Bearer expirado"));
        assertEquals(HttpStatus.UNAUTHORIZED, expired.getStatusCode());
        server.verify();
    }

    @Test
    void acceptsAdministratorForEvaluationOperations() {
        server.expect(requestTo(BASE_URL + "/api/usuarios/perfil"))
                .andRespond(withSuccess(
                        "{\"idUsuario\":1,\"rol\":\"ADMINISTRADOR\",\"activo\":true}",
                        MediaType.APPLICATION_JSON));

        var perfil = usuarioClient.validarSesion("Bearer admin");

        assertEquals(1, perfil.idUsuario());
        assertEquals("ADMINISTRADOR", perfil.rol());
        server.verify();
    }

    @Test
    void acceptsProfessorForEvaluationOperations() {
        String jwt = "Bearer profesor";
        server.expect(requestTo(BASE_URL + "/api/usuarios/perfil"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", jwt))
                .andExpect(header("X-Internal-Token", INTERNAL_TOKEN))
                .andRespond(withSuccess(
                        "{\"idUsuario\":2,\"rol\":\"PROFESOR\",\"activo\":true}",
                        MediaType.APPLICATION_JSON));

        var perfil = usuarioClient.validarSesion(jwt);

        assertEquals(2, perfil.idUsuario());
        assertEquals("PROFESOR", perfil.rol());
        server.verify();
    }

    @Test
    void rejectsRolesOutsideAllowedEvaluationRoles() {
        server.expect(requestTo(BASE_URL + "/api/usuarios/perfil"))
                .andRespond(withSuccess(
                        "{\"idUsuario\":7,\"rol\":\"INVITADO\",\"activo\":true}",
                        MediaType.APPLICATION_JSON));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> usuarioClient.validarSesion("Bearer invitado"));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        server.verify();
    }
}
