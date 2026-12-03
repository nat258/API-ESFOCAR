package com.esfocar.evaluaciones.repository;

import java.time.LocalDate;
import java.util.List;

import com.esfocar.evaluaciones.entity.EnsayoPregunta;
import com.esfocar.evaluaciones.entity.EnsayoPreguntaId;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface EnsayoPreguntaRepository
        extends JpaRepository<EnsayoPregunta, EnsayoPreguntaId> {

    List<EnsayoPregunta> findByIdIdEnsayoOrderByOrdenAsc(Integer idEnsayo);

    long countByIdIdEnsayo(Integer idEnsayo);

    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO ensayo_preguntas (id_ensayo, id_pregunta, orden, puntaje)
            SELECT :idEnsayo,
                   p.id_pregunta,
                   ROW_NUMBER() OVER (
                       ORDER BY md5(p.id_pregunta::text || CAST(:fecha AS text))
                   ) + :ordenInicial,
                   1
            FROM preguntas p
            WHERE p.activo = TRUE
              AND (
                  SELECT COUNT(*)
                  FROM alternativas a
                  WHERE a.id_pregunta = p.id_pregunta
              ) = 4
              AND (
                  SELECT COUNT(*)
                  FROM alternativas a
                  WHERE a.id_pregunta = p.id_pregunta
                    AND a.es_correcta = TRUE
              ) = 1
              AND NOT EXISTS (
                  SELECT 1
                  FROM ensayo_preguntas ep
                  WHERE ep.id_ensayo = :idEnsayo
                    AND ep.id_pregunta = p.id_pregunta
              )
            ORDER BY md5(p.id_pregunta::text || CAST(:fecha AS text))
            LIMIT :cantidad
            """, nativeQuery = true)
    int asignarPreguntasTrivia(
            @Param("idEnsayo") Integer idEnsayo,
            @Param("fecha") LocalDate fecha,
            @Param("ordenInicial") long ordenInicial,
            @Param("cantidad") int cantidad);

    @Query(value = """
            SELECT COUNT(*)
            FROM ensayo_preguntas ep
            JOIN preguntas p ON p.id_pregunta = ep.id_pregunta
            WHERE ep.id_ensayo = :idEnsayo
              AND (
                  p.activo IS DISTINCT FROM TRUE
                  OR (
                      SELECT COUNT(*)
                      FROM alternativas a
                      WHERE a.id_pregunta = p.id_pregunta
                  ) <> 4
                  OR (
                      SELECT COUNT(*)
                      FROM alternativas a
                      WHERE a.id_pregunta = p.id_pregunta
                        AND a.es_correcta = TRUE
                  ) <> 1
              )
            """, nativeQuery = true)
    long contarPreguntasTriviaInvalidas(@Param("idEnsayo") Integer idEnsayo);
}
