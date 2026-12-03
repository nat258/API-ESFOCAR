package com.esfocar.evaluaciones.repository;

import java.util.List;

import com.esfocar.evaluaciones.entity.Pregunta;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PreguntaRepository extends JpaRepository<Pregunta, Integer> {

    @Query(value = """
            SELECT p.id_pregunta AS "idPregunta",
                   p.enunciado AS "enunciado",
                   ep.orden AS "ordenPregunta",
                   a.id_alternativa AS "idAlternativa",
                   a.texto AS "textoAlternativa",
                   a.orden AS "ordenAlternativa",
                   r.id_alternativa AS "idAlternativaSeleccionada",
                   CASE
                       WHEN r.id_respuesta IS NOT NULL THEN seleccionada.es_correcta
                       ELSE NULL
                   END AS "esCorrecta",
                   CASE
                       WHEN r.id_respuesta IS NOT NULL THEN correcta.id_alternativa
                       ELSE NULL
                   END AS "idAlternativaCorrecta",
                   CASE
                       WHEN r.id_respuesta IS NOT NULL THEN correcta.texto
                       ELSE NULL
                   END AS "textoAlternativaCorrecta",
                   CASE
                       WHEN r.id_respuesta IS NOT NULL THEN p.retroalimentacion
                       ELSE NULL
                   END AS "retroalimentacion"
            FROM ensayo_preguntas ep
            JOIN preguntas p ON p.id_pregunta = ep.id_pregunta
            JOIN alternativas a ON a.id_pregunta = p.id_pregunta
            LEFT JOIN respuestas r
              ON r.id_intento = :idIntento
             AND r.id_pregunta = p.id_pregunta
            LEFT JOIN alternativas seleccionada
              ON seleccionada.id_alternativa = r.id_alternativa
            LEFT JOIN alternativas correcta
              ON correcta.id_pregunta = p.id_pregunta
             AND correcta.es_correcta = TRUE
             AND r.id_respuesta IS NOT NULL
            WHERE ep.id_ensayo = :idEnsayo
              AND p.activo = TRUE
            ORDER BY ep.orden, a.orden
            """, nativeQuery = true)
    List<PreguntaAlternativaProjection> cargarPreguntasDeIntento(
            @Param("idEnsayo") Integer idEnsayo,
            @Param("idIntento") Integer idIntento);

    interface PreguntaAlternativaProjection {
        Integer getIdPregunta();
        String getEnunciado();
        Integer getOrdenPregunta();
        Integer getIdAlternativa();
        String getTextoAlternativa();
        Integer getOrdenAlternativa();
        Integer getIdAlternativaSeleccionada();
        Boolean getEsCorrecta();
        Integer getIdAlternativaCorrecta();
        String getTextoAlternativaCorrecta();
        String getRetroalimentacion();
    }
}
