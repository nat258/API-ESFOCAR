package com.esfocar.documentos.service;

import java.util.regex.Pattern;

final class LogSanitizer {

    private static final int MAX_INPUT_LENGTH = 2048;
    private static final int MAX_OUTPUT_LENGTH = 500;
    private static final Pattern BEARER_TOKEN =
            Pattern.compile("(?i)Bearer\\s+[^\\s,\"'}]+");
    private static final Pattern API_KEY =
            Pattern.compile("(?i)\\bsb_(?:secret|publishable)_[A-Za-z0-9_-]+");
    private static final Pattern JWT =
            Pattern.compile("\\beyJ[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]{5,}\\b");
    private static final Pattern CREDENTIAL_VALUE = Pattern.compile(
            "(?i)(\"?(?:api[_-]?key|authorization|access[_-]?token|refresh[_-]?token|token|secret(?:[_-]?key)?|service[_-]?role|password)\"?\\s*[:=]\\s*\"?)[^\\s,\"'}]+");

    private LogSanitizer() {
    }

    static String sanitizar(String mensaje, String... secretos) {
        if (mensaje == null || mensaje.isBlank()) {
            return "<sin detalle>";
        }

        String sanitizado = mensaje.substring(
                0, Math.min(mensaje.length(), MAX_INPUT_LENGTH));
        if (secretos != null) {
            for (String secreto : secretos) {
                if (secreto != null && !secreto.isBlank()) {
                    sanitizado = sanitizado.replace(secreto, "[CLAVE REDACTADA]");
                }
            }
        }

        sanitizado = BEARER_TOKEN.matcher(sanitizado)
                .replaceAll("Bearer [TOKEN REDACTADO]");
        sanitizado = API_KEY.matcher(sanitizado)
                .replaceAll("[CLAVE SUPABASE REDACTADA]");
        sanitizado = JWT.matcher(sanitizado)
                .replaceAll("[JWT REDACTADO]");
        sanitizado = CREDENTIAL_VALUE.matcher(sanitizado)
                .replaceAll("$1[VALOR REDACTADO]");
        sanitizado = sanitizado.replaceAll("[\\r\\n\\t]+", " ");

        return sanitizado.substring(
                0, Math.min(sanitizado.length(), MAX_OUTPUT_LENGTH));
    }
}
