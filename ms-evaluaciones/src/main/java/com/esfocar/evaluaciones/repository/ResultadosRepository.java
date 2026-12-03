package com.esfocar.evaluaciones.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ResultadosRepository extends Repository<com.esfocar.evaluaciones.entity.Intento, Integer> {

    @Query(value = """
            SELECT i.id_intento AS "idIntento",
                   i.id_ensayo AS "idEnsayo",
                   e.titulo AS "ensayo",
                   e.tipo_evaluacion AS "tipoEvaluacion",
                   i.estado AS "estado",
                   i.fecha_inicio AS "fechaInicio",
                   i.fecha_termino AS "fechaTermino",
                   COUNT(ep.id_pregunta) AS "totalPreguntas",
                   COUNT(r.id_respuesta) AS "respondidas",
                   COUNT(r.id_respuesta) FILTER (WHERE a.es_correcta = TRUE) AS "correctas",
                   COUNT(r.id_respuesta) FILTER (WHERE a.es_correcta = FALSE) AS "incorrectas",
                   COUNT(ep.id_pregunta) - COUNT(r.id_respuesta) AS "sinResponder",
                   COALESCE(SUM(ep.puntaje), 0) AS "puntajeTotal",
                   COALESCE(SUM(
                       CASE WHEN a.es_correcta = TRUE THEN ep.puntaje ELSE 0 END
                   ), 0) AS "puntajeObtenido",
                   CASE
                       WHEN COALESCE(SUM(ep.puntaje), 0) = 0 THEN 0
                       ELSE ROUND(
                           100.0 * COALESCE(SUM(
                               CASE WHEN a.es_correcta = TRUE THEN ep.puntaje ELSE 0 END
                           ), 0) / SUM(ep.puntaje),
                           2
                       )
                   END AS "porcentaje",
                   GREATEST(
                       0,
                       EXTRACT(EPOCH FROM (
                           COALESCE(i.fecha_termino, CURRENT_TIMESTAMP) - i.fecha_inicio
                       ))::bigint
                   ) AS "tiempoSegundos"
            FROM intentos i
            JOIN ensayos e ON e.id_ensayo = i.id_ensayo
            LEFT JOIN ensayo_preguntas ep ON ep.id_ensayo = e.id_ensayo
            LEFT JOIN respuestas r
              ON r.id_intento = i.id_intento
             AND r.id_pregunta = ep.id_pregunta
            LEFT JOIN alternativas a ON a.id_alternativa = r.id_alternativa
            WHERE i.id_intento = :idIntento
            GROUP BY i.id_intento, i.id_ensayo, e.titulo, e.tipo_evaluacion,
                     i.estado, i.fecha_inicio, i.fecha_termino
            """, nativeQuery = true)
    Optional<ResultadoProjection> resumenIntento(
            @Param("idIntento") Integer idIntento);

    @Query(value = """
            SELECT i.id_intento AS "idIntento",
                   i.id_ensayo AS "idEnsayo",
                   e.titulo AS "ensayo",
                   e.tipo_evaluacion AS "tipoEvaluacion",
                   i.estado AS "estado",
                   i.fecha_inicio AS "fechaInicio",
                   i.fecha_termino AS "fechaTermino",
                   COUNT(ep.id_pregunta) AS "totalPreguntas",
                   COUNT(r.id_respuesta) AS "respondidas",
                   COUNT(r.id_respuesta) FILTER (WHERE a.es_correcta = TRUE) AS "correctas",
                   COUNT(r.id_respuesta) FILTER (WHERE a.es_correcta = FALSE) AS "incorrectas",
                   COUNT(ep.id_pregunta) - COUNT(r.id_respuesta) AS "sinResponder",
                   COALESCE(SUM(ep.puntaje), 0) AS "puntajeTotal",
                   COALESCE(SUM(
                       CASE WHEN a.es_correcta = TRUE THEN ep.puntaje ELSE 0 END
                   ), 0) AS "puntajeObtenido",
                   CASE
                       WHEN COALESCE(SUM(ep.puntaje), 0) = 0 THEN 0
                       ELSE ROUND(
                           100.0 * COALESCE(SUM(
                               CASE WHEN a.es_correcta = TRUE THEN ep.puntaje ELSE 0 END
                           ), 0) / SUM(ep.puntaje),
                           2
                       )
                   END AS "porcentaje",
                   GREATEST(
                       0,
                       EXTRACT(EPOCH FROM (
                           COALESCE(i.fecha_termino, CURRENT_TIMESTAMP) - i.fecha_inicio
                       ))::bigint
                   ) AS "tiempoSegundos"
            FROM intentos i
            JOIN ensayos e ON e.id_ensayo = i.id_ensayo
            LEFT JOIN ensayo_preguntas ep ON ep.id_ensayo = e.id_ensayo
            LEFT JOIN respuestas r
              ON r.id_intento = i.id_intento
             AND r.id_pregunta = ep.id_pregunta
            LEFT JOIN alternativas a ON a.id_alternativa = r.id_alternativa
            WHERE i.id_usuario = :idUsuario
              AND i.estado IN ('FINALIZADO', 'ABANDONADO')
            GROUP BY i.id_intento, i.id_ensayo, e.titulo, e.tipo_evaluacion,
                     i.estado, i.fecha_inicio, i.fecha_termino
            ORDER BY COALESCE(i.fecha_termino, i.fecha_inicio) DESC
            """, nativeQuery = true)
    List<ResultadoProjection> historialUsuario(
            @Param("idUsuario") Integer idUsuario);

    @Query(value = """
            SELECT c.id_categoria AS "idCategoria",
                   c.nombre AS "categoria",
                   COUNT(r.id_respuesta) AS "preguntasRespondidas",
                   COUNT(r.id_respuesta) FILTER (WHERE a.es_correcta = TRUE) AS "correctas",
                   COUNT(r.id_respuesta) FILTER (WHERE a.es_correcta = FALSE) AS "incorrectas",
                   CASE
                       WHEN COUNT(r.id_respuesta) = 0 THEN 0
                       ELSE ROUND(
                           100.0 * COUNT(r.id_respuesta)
                               FILTER (WHERE a.es_correcta = TRUE)
                           / COUNT(r.id_respuesta),
                           2
                       )
                   END AS "porcentajeCorrectas"
            FROM intentos i
            JOIN ensayo_preguntas ep ON ep.id_ensayo = i.id_ensayo
            JOIN preguntas p ON p.id_pregunta = ep.id_pregunta
            JOIN categorias c ON c.id_categoria = p.id_categoria
            JOIN respuestas r
              ON r.id_intento = i.id_intento
             AND r.id_pregunta = p.id_pregunta
            JOIN alternativas a ON a.id_alternativa = r.id_alternativa
            WHERE i.id_usuario = :idUsuario
              AND i.estado = 'FINALIZADO'
            GROUP BY c.id_categoria, c.nombre
            ORDER BY c.nombre
            """, nativeQuery = true)
    List<CategoriaProjection> rendimientoCategorias(
            @Param("idUsuario") Integer idUsuario);

    @Query(value = """
            SELECT CAST(
                       i.fecha_termino AT TIME ZONE 'America/Santiago'
                       AS date
                   ) AS "fecha",
                   COUNT(DISTINCT i.id_intento) AS "evaluaciones",
                   CASE
                       WHEN SUM(ep.puntaje) = 0 THEN 0
                       ELSE ROUND(
                           100.0 * SUM(
                               CASE WHEN a.es_correcta = TRUE THEN ep.puntaje ELSE 0 END
                           ) / SUM(ep.puntaje),
                           2
                       )
                   END AS "porcentajePromedio"
            FROM intentos i
            JOIN ensayo_preguntas ep ON ep.id_ensayo = i.id_ensayo
            LEFT JOIN respuestas r
              ON r.id_intento = i.id_intento
             AND r.id_pregunta = ep.id_pregunta
            LEFT JOIN alternativas a ON a.id_alternativa = r.id_alternativa
            WHERE i.id_usuario = :idUsuario
              AND i.estado = 'FINALIZADO'
              AND i.fecha_termino IS NOT NULL
            GROUP BY CAST(
                         i.fecha_termino AT TIME ZONE 'America/Santiago'
                         AS date
                     )
            ORDER BY "fecha"
            """, nativeQuery = true)
    List<EvolucionProjection> evolucion(
            @Param("idUsuario") Integer idUsuario);

    interface ResultadoProjection {
        Integer getIdIntento();
        Integer getIdEnsayo();
        String getEnsayo();
        String getTipoEvaluacion();
        String getEstado();
        Instant getFechaInicio();
        Instant getFechaTermino();
        Long getTotalPreguntas();
        Long getRespondidas();
        Long getCorrectas();
        Long getIncorrectas();
        Long getSinResponder();
        BigDecimal getPuntajeTotal();
        BigDecimal getPuntajeObtenido();
        BigDecimal getPorcentaje();
        Long getTiempoSegundos();
    }

    interface CategoriaProjection {
        Integer getIdCategoria();
        String getCategoria();
        Long getPreguntasRespondidas();
        Long getCorrectas();
        Long getIncorrectas();
        BigDecimal getPorcentajeCorrectas();
    }

    interface EvolucionProjection {
        LocalDate getFecha();
        Long getEvaluaciones();
        BigDecimal getPorcentajePromedio();
    }
}
