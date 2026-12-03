package com.esfocar.documentos.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogSanitizerTest {

    @Test
    void redactsConfiguredKeysBearerTokensAndCredentialFields() {
        String secret = "sb_secret_private-value";
        String jwt = "eyJhbGciOiJIUzI1NiJ9.eyJyb2xlIjoiYWRtaW4ifQ.signature";
        String message = "error=" + secret
                + " Authorization: Bearer " + jwt
                + " apikey=private-api-key";

        String sanitized = LogSanitizer.sanitizar(message, secret);

        assertTrue(sanitized.contains("error="));
        assertFalse(sanitized.contains(secret));
        assertFalse(sanitized.contains(jwt));
        assertFalse(sanitized.contains("private-api-key"));
    }
}
