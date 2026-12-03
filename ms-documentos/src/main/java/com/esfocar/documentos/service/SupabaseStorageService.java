package com.esfocar.documentos.service;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class SupabaseStorageService {

    private static final Logger log =
            LoggerFactory.getLogger(SupabaseStorageService.class);
    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;
    private static final byte[] PDF_HEADER = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final String supabaseUrl;
    private final String secretKey;
    private final String bucket;
    private final RestClient restClient;

    @Autowired
    public SupabaseStorageService(
            @Value("${supabase.url}") String supabaseUrl,
            @Value("${supabase.secret-key}") String secretKey,
            @Value("${supabase.bucket}") String bucket) {
        this(supabaseUrl, secretKey, bucket, crearRestClient(supabaseUrl));
    }

    SupabaseStorageService(
            String supabaseUrl,
            String secretKey,
            String bucket,
            RestClient restClient) {
        this.supabaseUrl = quitarBarraFinal(supabaseUrl);
        this.secretKey = secretKey;
        this.bucket = bucket;
        this.restClient = restClient;
    }

    public String subirPdf(MultipartFile archivo) {
        log.info(
                "Archivo recibido para validación; tamañoBytes={}",
                archivo == null ? 0 : archivo.getSize());

        byte[] contenido;
        try {
            contenido = validarYLeer(archivo);
        } catch (ResponseStatusException exception) {
            log.warn(
                    "Archivo rechazado durante la validación; HTTP {}: {}",
                    exception.getStatusCode().value(),
                    exception.getReason());
            throw exception;
        }

        log.info("PDF validado; tamañoBytes={}", contenido.length);
        String nombreArchivo = UUID.randomUUID() + ".pdf";
        String tipoClave = secretKey.startsWith("sb_secret_")
                ? "sb_secret"
                : "service_role";

        try {
            log.info(
                    "Iniciando subida a Supabase Storage; bucket={}, objeto={}, tipoClave={}",
                    bucket,
                    nombreArchivo,
                    tipoClave);

            ResponseEntity<Void> respuesta = restClient.post()
                    .uri("/storage/v1/object/{bucket}/{nombre}", bucket, nombreArchivo)
                    .contentType(MediaType.APPLICATION_PDF)
                    .headers(headers -> {
                        headers.set("apikey", secretKey);
                        if (!secretKey.startsWith("sb_secret_")) {
                            headers.setBearerAuth(secretKey);
                        }
                    })
                    .body(contenido)
                    .retrieve()
                    .toBodilessEntity();

            log.info(
                    "Supabase Storage respondió HTTP {} para bucket={}, objeto={}",
                    respuesta.getStatusCode().value(),
                    bucket,
                    nombreArchivo);
        } catch (RestClientResponseException exception) {
            log.error(
                    "Supabase Storage respondió HTTP {} para bucket={}, objeto={}; detalle={}",
                    exception.getStatusCode().value(),
                    bucket,
                    nombreArchivo,
                    LogSanitizer.sanitizar(
                            exception.getResponseBodyAsString(),
                            secretKey));
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Supabase Storage rechazo la subida del archivo",
                    exception);
        } catch (ResourceAccessException exception) {
            boolean timeout = esTimeout(exception);
            log.error(
                    "Fallo de {} con Supabase Storage para bucket={}, objeto={}: {}",
                    timeout ? "tiempo de espera" : "conexión",
                    bucket,
                    nombreArchivo,
                    LogSanitizer.sanitizar(causaMasEspecifica(exception).getMessage(), secretKey));
            HttpStatus status = timeout
                    ? HttpStatus.GATEWAY_TIMEOUT
                    : HttpStatus.BAD_GATEWAY;
            throw new ResponseStatusException(
                    status,
                    "No fue posible comunicarse con Supabase Storage",
                    exception);
        } catch (RestClientException exception) {
            log.error(
                    "Error del cliente HTTP de Supabase Storage para bucket={}, objeto={}: {}",
                    bucket,
                    nombreArchivo,
                    LogSanitizer.sanitizar(exception.getMessage(), secretKey));
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Error al procesar la respuesta de Supabase Storage",
                    exception);
        }

        return UriComponentsBuilder.fromUriString(supabaseUrl)
                .pathSegment(
                        "storage",
                        "v1",
                        "object",
                        "public",
                        bucket,
                        nombreArchivo)
                .build()
                .encode()
                .toUriString();
    }

    private byte[] validarYLeer(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El archivo PDF no puede estar vacio");
        }

        if (archivo.getSize() > MAX_FILE_SIZE_BYTES) {
            throw archivoDemasiadoGrande();
        }

        if (!esTipoPdf(archivo.getContentType())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El encabezado del archivo debe indicar application/pdf");
        }

        try {
            byte[] contenido = archivo.getBytes();
            if (contenido.length == 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El archivo PDF no puede estar vacio");
            }
            if (contenido.length > MAX_FILE_SIZE_BYTES) {
                throw archivoDemasiadoGrande();
            }
            if (!tieneEncabezadoPdf(contenido)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El contenido del archivo no corresponde a un PDF");
            }
            return contenido;
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No fue posible leer el archivo PDF",
                    exception);
        }
    }

    private boolean esTipoPdf(String contentType) {
        if (contentType == null) {
            return false;
        }
        try {
            MediaType mediaType = MediaType.parseMediaType(contentType);
            return "application".equalsIgnoreCase(mediaType.getType())
                    && "pdf".equalsIgnoreCase(mediaType.getSubtype());
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private boolean tieneEncabezadoPdf(byte[] contenido) {
        if (contenido.length < PDF_HEADER.length) {
            return false;
        }
        for (int i = 0; i < PDF_HEADER.length; i++) {
            if (contenido[i] != PDF_HEADER[i]) {
                return false;
            }
        }
        return true;
    }

    private ResponseStatusException archivoDemasiadoGrande() {
        return new ResponseStatusException(
                HttpStatus.CONTENT_TOO_LARGE,
                "El archivo PDF no puede superar los 10 MB");
    }

    private boolean esTimeout(Throwable exception) {
        for (Throwable causa = exception; causa != null; causa = causa.getCause()) {
            if (causa instanceof SocketTimeoutException
                    || causa instanceof HttpTimeoutException) {
                return true;
            }
        }
        return false;
    }

    private Throwable causaMasEspecifica(Throwable exception) {
        Throwable causa = exception;
        while (causa.getCause() != null) {
            causa = causa.getCause();
        }
        return causa;
    }

    private static RestClient crearRestClient(String supabaseUrl) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(30));

        return RestClient.builder()
                .baseUrl(quitarBarraFinal(supabaseUrl))
                .requestFactory(requestFactory)
                .build();
    }

    private static String quitarBarraFinal(String url) {
        return url.replaceAll("/+$", "");
    }
}
