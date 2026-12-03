package com.esfocar.documentos.service;

import java.net.SocketTimeoutException;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class SupabaseStorageServiceTest {

    private static final String SUPABASE_URL = "https://proyecto.supabase.co";
    private static final String BUCKET = "documentos-esfocar";
    private static final byte[] PDF = "%PDF-1.7\ncontenido".getBytes();

    private MockRestServiceServer server;
    private SupabaseStorageService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(SUPABASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        service = new SupabaseStorageService(
                SUPABASE_URL,
                "legacy-service-role-key",
                BUCKET,
                builder.build());
    }

    @Test
    void rejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile(
                "archivo", "vacio.pdf", MediaType.APPLICATION_PDF_VALUE, new byte[0]);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.subirPdf(file));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void rejectsNonPdfContentEvenWhenHeaderClaimsPdf() {
        MockMultipartFile file = new MockMultipartFile(
                "archivo",
                "documento.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "esto no es un PDF".getBytes());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.subirPdf(file));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void rejectsPdfContentWithIncorrectContentType() {
        MockMultipartFile file = new MockMultipartFile(
                "archivo", "documento.pdf", "text/plain", PDF);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.subirPdf(file));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void rejectsFilesLargerThanTenMegabytes() {
        MockMultipartFile file = new MockMultipartFile(
                "archivo",
                "documento.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                new byte[10 * 1024 * 1024 + 1]);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.subirPdf(file));

        assertEquals(HttpStatus.CONTENT_TOO_LARGE, exception.getStatusCode());
    }

    @Test
    void uploadsWithLegacyServiceRoleHeadersAndReturnsPublicUrl() {
        server.expect(request -> {
                    assertEquals(
                            "/storage/v1/object/" + BUCKET,
                            request.getURI().getPath().replaceFirst("/[0-9a-f-]+\\.pdf$", ""));
                    assertTrue(Pattern.matches(
                            "/storage/v1/object/" + BUCKET + "/[0-9a-f-]{36}\\.pdf",
                            request.getURI().getPath()));
                })
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("apikey", "legacy-service-role-key"))
                .andExpect(header("Authorization", "Bearer legacy-service-role-key"))
                .andRespond(withStatus(HttpStatus.OK));

        String url = service.subirPdf(pdf());

        assertTrue(url.matches(
                SUPABASE_URL + "/storage/v1/object/public/" + BUCKET
                        + "/[0-9a-f-]{36}\\.pdf"));
        server.verify();
    }

    @Test
    void usesModernSecretKeyAsApiKeyWithoutBearerHeader() {
        RestClient.Builder builder = RestClient.builder().baseUrl(SUPABASE_URL);
        MockRestServiceServer modernServer =
                MockRestServiceServer.bindTo(builder).build();
        SupabaseStorageService modernService = new SupabaseStorageService(
                SUPABASE_URL,
                "sb_secret_test-key",
                BUCKET,
                builder.build());

        modernServer.expect(request -> assertTrue(
                        request.getURI().getPath().matches(
                                "/storage/v1/object/" + BUCKET + "/[0-9a-f-]{36}\\.pdf")))
                .andExpect(header("apikey", "sb_secret_test-key"))
                .andExpect(headerDoesNotExist("Authorization"))
                .andRespond(withStatus(HttpStatus.OK));

        modernService.subirPdf(pdf());

        modernServer.verify();
    }

    @Test
    void mapsSupabaseHttpFailureToBadGateway() {
        server.expect(request -> assertTrue(
                        request.getURI().getPath().startsWith(
                                "/storage/v1/object/" + BUCKET + "/")))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.subirPdf(pdf()));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
        server.verify();
    }

    @Test
    void mapsSupabaseTimeoutToGatewayTimeout() {
        server.expect(request -> assertTrue(
                        request.getURI().getPath().startsWith(
                                "/storage/v1/object/" + BUCKET + "/")))
                .andRespond(withException(new SocketTimeoutException("timeout")));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.subirPdf(pdf()));

        assertEquals(HttpStatus.GATEWAY_TIMEOUT, exception.getStatusCode());
        server.verify();
    }

    private MockMultipartFile pdf() {
        return new MockMultipartFile(
                "archivo", "documento.pdf", MediaType.APPLICATION_PDF_VALUE, PDF);
    }
}
