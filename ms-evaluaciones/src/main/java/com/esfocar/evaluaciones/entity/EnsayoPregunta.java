package com.esfocar.evaluaciones.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ensayo_preguntas")
@Getter
@Setter
@NoArgsConstructor
public class EnsayoPregunta {

    @EmbeddedId
    private EnsayoPreguntaId id;

    private Integer orden;
    private Integer puntaje;

    public EnsayoPregunta(Integer idEnsayo, Integer idPregunta, Integer orden, Integer puntaje) {
        this.id = new EnsayoPreguntaId(idEnsayo, idPregunta);
        this.orden = orden;
        this.puntaje = puntaje;
    }
}
