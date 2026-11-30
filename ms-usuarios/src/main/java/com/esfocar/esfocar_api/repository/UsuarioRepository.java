package com.esfocar.esfocar_api.repository;

import com.esfocar.esfocar_api.entity.Usuario;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository
        extends JpaRepository<Usuario, Integer> {

    // Buscar usuario por ID incluyendo su rol
    @Override
    @EntityGraph(attributePaths = "rol")  //cuando busquemos un usuario mediante su ID, Hibernate también recupere su rol.
    Optional<Usuario> findById(Integer id);

    // Buscar usuario por correo
    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    // Buscar usuario por RUN
    Optional<Usuario> findByRun(String run);

    // Verificar si existe un correo registrado
    boolean existsByCorreoIgnoreCase(String correo);

    // Verificar si existe un RUN registrado
    boolean existsByRun(String run);

    // Listar usuarios activos
    List<Usuario> findByActivoTrue();

    // Listar usuarios segun su rol 
    List<Usuario> findByRol_Nombre(String nombre);

    // Listar usuarios activos segun su rol
    List<Usuario> findByRol_NombreAndActivoTrue(String nombre);
}
