package com.esfocar.evaluaciones.entity;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class EnsayoPreguntaId implements Serializable {

    @Column(name = "id_ensayo")
    private Integer idEnsayo;

    @Column(name = "id_pregunta")
    private Integer idPregunta;

    public EnsayoPreguntaId(Integer idEnsayo, Integer idPregunta) {
        this.idEnsayo = idEnsayo;
        this.idPregunta = idPregunta;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof EnsayoPreguntaId that)) {
            return false;
        }
        return Objects.equals(idEnsayo, that.idEnsayo)
                && Objects.equals(idPregunta, that.idPregunta);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idEnsayo, idPregunta);
    }
}
