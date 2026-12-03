package com.esfocar.evaluaciones.entity;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "respuestas")
@Getter
@Setter
@NoArgsConstructor
public class Respuesta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_respuesta")
    private Integer idRespuesta;

    @Column(name = "id_intento")
    private Integer idIntento;

    @Column(name = "id_pregunta")
    private Integer idPregunta;

    @Column(name = "id_alternativa")
    private Integer idAlternativa;

    @Column(name = "fecha_respuesta")
    private OffsetDateTime fechaRespuesta;
}
