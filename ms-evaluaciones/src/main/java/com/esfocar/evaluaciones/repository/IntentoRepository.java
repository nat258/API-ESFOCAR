package com.esfocar.evaluaciones.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.esfocar.evaluaciones.entity.EstadoIntento;
import com.esfocar.evaluaciones.entity.Intento;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface IntentoRepository extends JpaRepository<Intento, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select i from Intento i
            where i.idIntento = :id
              and i.idUsuario = :idUsuario
            """)
    Optional<Intento> bloquearDeUsuario(
            @Param("id") Integer id,
            @Param("idUsuario") Integer idUsuario);

    Optional<Intento> findByIdIntentoAndIdUsuario(
            Integer idIntento,
            Integer idUsuario);

    Optional<Intento> findByIdUsuarioAndFechaTrivia(
            Integer idUsuario,
            LocalDate fechaTrivia);

    boolean existsByIdEnsayo(Integer idEnsayo);

    Optional<Intento> findFirstByIdUsuarioAndIdEnsayoAndEstadoOrderByFechaInicioDesc(
            Integer idUsuario,
            Integer idEnsayo,
            EstadoIntento estado);

    List<Intento> findByIdUsuarioOrderByFechaInicioDesc(Integer idUsuario);

    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO intentos
                (id_usuario, id_ensayo, fecha_inicio, fecha_termino, estado, fecha_trivia)
            SELECT :idUsuario,
                   e.id_ensayo,
                   :fechaInicio,
                   NULL,
                   'EN_PROGRESO',
                   :fechaTrivia
            FROM ensayos e
            WHERE e.id_ensayo = :idEnsayo
              AND e.tipo_evaluacion = 'TRIVIA'
              AND e.fecha_trivia = :fechaTrivia
              AND e.publicado = TRUE
              AND e.activo = TRUE
            ON CONFLICT (id_usuario, fecha_trivia)
                WHERE fecha_trivia IS NOT NULL
            DO NOTHING
            """, nativeQuery = true)
    int crearTriviaSiNoExiste(
            @Param("idUsuario") Integer idUsuario,
            @Param("idEnsayo") Integer idEnsayo,
            @Param("fechaInicio") java.time.OffsetDateTime fechaInicio,
            @Param("fechaTrivia") LocalDate fechaTrivia);
}
