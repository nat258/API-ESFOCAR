
package com.esfocar.esfocar_api.security;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    // Evitar registrar el filtro JWT dos veces
    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter>
            jwtFilterRegistration() {

        var registro =
                new FilterRegistrationBean<>(jwtFilter);

        registro.setEnabled(false);

        return registro;
    }

    // ==========================================
    // CONFIGURACION DE SEGURIDAD
    // ==========================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Value("${ms.usuarios.internal-token}") String internalToken)
            throws Exception {

        http

            // Desactivar CSRF para API REST con JWT
            .csrf(AbstractHttpConfigurer::disable)

            // Desactivar formularios de Spring Security
            .formLogin(AbstractHttpConfigurer::disable)

            // Desactivar autenticacion HTTP Basic
            .httpBasic(AbstractHttpConfigurer::disable)

            // No almacenar sesiones en el servidor
            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS))

            // Manejar errores de autenticacion y permisos
            .exceptionHandling(error -> error

                .authenticationEntryPoint(
                    (request, response, exception) -> {

                        response.setStatus(401);
                        response.setContentType(
                                "application/json");
                        response.setCharacterEncoding("UTF-8");

                        response.getWriter().write(
                            "{\"estado\":401,\"mensaje\":\"Autenticacion requerida\"}");
                    })

                .accessDeniedHandler(
                    (request, response, exception) -> {

                        response.setStatus(403);
                        response.setContentType(
                                "application/json");
                        response.setCharacterEncoding("UTF-8");

                        response.getWriter().write(
                            "{\"estado\":403,\"mensaje\":\"Acceso denegado\"}");
                    }))

            // ==================================
            // PERMISOS DE LOS ENDPOINTS
            // ==================================

            .authorizeHttpRequests(auth -> auth

                // Registro e inicio de sesion publicos
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/registro",
                    "/api/auth/login"
                ).permitAll()

                // Verificacion temporal de conexion
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/conexion"
                ).permitAll()

                // Health check de Render sin exponer informacion interna
                .requestMatchers(
                    HttpMethod.GET,
                    "/actuator/health"
                ).permitAll()

                // Validacion interna, protegida por el token de servicio
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/usuarios/*/validacion"
                ).permitAll()

                // Perfil propio de usuarios autenticados
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/usuarios/perfil"
                ).hasAnyRole(
                    "ESTUDIANTE",
                    "PROFESOR",
                    "ADMINISTRADOR")

                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/usuarios/perfil"
                ).hasAnyRole(
                    "ESTUDIANTE",
                    "ADMINISTRADOR")

                // Gestion de usuarios solo administrador
                .requestMatchers(
                    "/api/usuarios",
                    "/api/usuarios/**"
                ).hasRole("ADMINISTRADOR")

                // Bloquear cualquier otra solicitud
                .anyRequest().denyAll())

            // Incorporar filtro JWT
            .addFilterBefore(
                jwtFilter,
                UsernamePasswordAuthenticationFilter.class)

            // Validar el token interno antes del filtro JWT
            .addFilterBefore(
                new InternalServiceAuthenticationFilter(internalToken),
                JwtAuthenticationFilter.class);

        return http.build();
    }
}
