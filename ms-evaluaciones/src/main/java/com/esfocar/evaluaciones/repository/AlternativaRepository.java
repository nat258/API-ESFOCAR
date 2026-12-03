package com.esfocar.evaluaciones.repository;

import java.util.List;
import java.util.Optional;

import com.esfocar.evaluaciones.entity.Alternativa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AlternativaRepository extends JpaRepository<Alternativa, Integer> {

    Optional<Alternativa> findByIdAlternativaAndIdPregunta(
            Integer idAlternativa,
            Integer idPregunta);

    List<Alternativa> findByIdPreguntaOrderByOrdenAsc(Integer idPregunta);

    @Query("""
            select a from Alternativa a
            where a.idPregunta = :idPregunta
              and a.esCorrecta = true
            """)
    Optional<Alternativa> buscarCorrecta(@Param("idPregunta") Integer idPregunta);
}
