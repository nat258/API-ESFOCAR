package com.esfocar.documentos.service;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(
        classes = UsuarioClientEnvironmentTest.TestApplication.class,
        properties = "ms.usuarios.internal-token=test-internal-token")
@ActiveProfiles("render")
class UsuarioClientEnvironmentTest {

    private static final AtomicReference<String> authorization =
            new AtomicReference<>();
    private static final AtomicReference<String> serviceToken =
            new AtomicReference<>();
    private static final AtomicReference<String> requestPath =
            new AtomicReference<>();
    private static HttpServer server;

    @Autowired
    private UsuarioClient usuarioClient;

    @Autowired
    private Environment environment;

    private static void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/usuarios/perfil", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            serviceToken.set(
                    exchange.getRequestHeaders().getFirst(UsuarioClient.TOKEN_HEADER));
            requestPath.set(exchange.getRequestURI().getPath());

            byte[] body = "{\"rol\":\"ADMINISTRADOR\"}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var responseBody = exchange.getResponseBody()) {
                responseBody.write(body);
            }
        });
        server.start();
    }

    @AfterAll
    static void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @DynamicPropertySource
    static void overrideUsersServiceUrl(DynamicPropertyRegistry registry) {
        try {
            startServer();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not start test HTTP server", exception);
        }
        registry.add(
                "MS_USUARIOS_BASE_URL",
                () -> "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @Test
    void renderProfileUsesEnvironmentUrlAndForwardsJwtAndInternalToken() {
        usuarioClient.validarAdministrador("Bearer jwt-admin-test");

        assertEquals(
                "http://127.0.0.1:" + server.getAddress().getPort(),
                environment.getProperty("ms.usuarios.base-url"));
        assertEquals("/api/usuarios/perfil", requestPath.get());
        assertEquals("Bearer jwt-admin-test", authorization.get());
        assertEquals("test-internal-token", serviceToken.get());
    }

    @SpringBootConfiguration
    @Import(UsuarioClient.class)
    static class TestApplication {
    }
}

@SpringBootTest(
        classes = UsuarioClientRenderDefaultUrlTest.TestApplication.class,
        properties = "ms.usuarios.internal-token=test-internal-token")
@ActiveProfiles("render")
class UsuarioClientRenderDefaultUrlTest {

    @Autowired
    private Environment environment;

    @Test
    void renderProfileDefaultsToPublicUsersServiceUrl() {
        assertEquals(
                "https://ms-usuarios-50y7.onrender.com",
                environment.getProperty("ms.usuarios.base-url"));
    }

    @SpringBootConfiguration
    @Import(UsuarioClient.class)
    static class TestApplication {
    }
}
