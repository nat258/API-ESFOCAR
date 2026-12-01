package com.esfocar.esfocar_api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class InternalServiceAuthenticationFilter extends OncePerRequestFilter {

    public static final String TOKEN_HEADER = "X-Internal-Token";

    private static final String VALIDATION_PATH =
            "/api/usuarios/*/validacion";
    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private final byte[] expectedToken;

    public InternalServiceAuthenticationFilter(String internalToken) {
        if (internalToken == null || internalToken.isBlank()) {
            throw new IllegalArgumentException(
                    "La credencial interna de ms-usuarios es obligatoria");
        }
        this.expectedToken = internalToken.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String requestPath = request.getRequestURI()
                .substring(request.getContextPath().length());
        if (!HttpMethod.GET.matches(request.getMethod())
                || !PATH_MATCHER.match(VALIDATION_PATH, requestPath)) {
            filterChain.doFilter(request, response);
            return;
        }

        String suppliedToken = request.getHeader(TOKEN_HEADER);
        if (suppliedToken == null || !MessageDigest.isEqual(
                expectedToken,
                suppliedToken.getBytes(StandardCharsets.UTF_8))) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Credencial de servicio inválida");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
