package com.esfocar.evaluaciones.entity;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "intentos")
@Getter
@Setter
@NoArgsConstructor
public class Intento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_intento")
    private Integer idIntento;

    @Column(name = "id_usuario")
    private Integer idUsuario;

    @Column(name = "id_ensayo")
    private Integer idEnsayo;

    @Column(name = "fecha_inicio")
    private OffsetDateTime fechaInicio;

    @Column(name = "fecha_termino")
    private OffsetDateTime fechaTermino;

    @Enumerated(EnumType.STRING)
    private EstadoIntento estado;

    @Column(name = "fecha_trivia")
    private LocalDate fechaTrivia;
}
