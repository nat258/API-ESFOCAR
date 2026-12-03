package com.esfocar.evaluaciones.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.esfocar.evaluaciones.entity.Ensayo;
import com.esfocar.evaluaciones.entity.TipoEvaluacion;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface EnsayoRepository extends JpaRepository<Ensayo, Integer> {

    List<Ensayo> findByTipoEvaluacionAndActivoTrueAndPublicadoTrueOrderByIdEnsayoAsc(
            TipoEvaluacion tipoEvaluacion);

    Optional<Ensayo> findByIdEnsayoAndTipoEvaluacionAndActivoTrueAndPublicadoTrue(
            Integer idEnsayo,
            TipoEvaluacion tipoEvaluacion);

    Optional<Ensayo> findByTipoEvaluacionAndFechaTrivia(
            TipoEvaluacion tipoEvaluacion,
            LocalDate fechaTrivia);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select e from Ensayo e
            where e.idEnsayo = :id
            """)
    Optional<Ensayo> bloquearPorId(@Param("id") Integer id);

    @Query(value = """
            INSERT INTO ensayos
                (titulo, descripcion, duracion_minutos, id_usuario_creador, fecha_creacion,
                 publicado, activo, tipo_evaluacion, fecha_trivia)
            VALUES
                (:titulo, :descripcion, 0, NULL, CURRENT_TIMESTAMP,
                 FALSE, TRUE, 'TRIVIA', :fecha)
            ON CONFLICT (fecha_trivia)
                WHERE tipo_evaluacion = 'TRIVIA'
            DO NOTHING
            """, nativeQuery = true)
    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true)
    int crearTriviaSiNoExiste(
            @Param("titulo") String titulo,
            @Param("descripcion") String descripcion,
            @Param("fecha") LocalDate fecha);
}
