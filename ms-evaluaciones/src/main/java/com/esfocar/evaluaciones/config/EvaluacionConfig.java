package com.esfocar.evaluaciones.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EvaluacionConfig {

    public static final ZoneId ZONA_EVALUACIONES =
            ZoneId.of("America/Santiago");

    @Bean
    public Clock clockEvaluaciones() {
        return Clock.system(ZONA_EVALUACIONES);
    }
}
