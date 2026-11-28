
package com.esfocar.esfocar_api.controller;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

@RestController
public class ConexionController {

    private final JdbcTemplate jdbcTemplate;

    public ConexionController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/api/conexion")
    public Map<String, Object> verificarConexion() {

        String baseDatos = jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class);

        return Map.of(
                "estado", "Conexion exitosa",
                "baseDatos", baseDatos,
                "motor", "PostgreSQL"
        );
    }
}
