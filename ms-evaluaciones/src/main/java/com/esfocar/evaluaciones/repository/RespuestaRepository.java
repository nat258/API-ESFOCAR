package com.esfocar.evaluaciones.repository;

import java.util.List;
import java.util.Optional;

import com.esfocar.evaluaciones.entity.Respuesta;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RespuestaRepository extends JpaRepository<Respuesta, Integer> {

    Optional<Respuesta> findByIdIntentoAndIdPregunta(
            Integer idIntento,
            Integer idPregunta);

    List<Respuesta> findByIdIntentoOrderByFechaRespuestaAsc(Integer idIntento);

    long countByIdIntento(Integer idIntento);
}
