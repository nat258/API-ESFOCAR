package com.esfocar.documentos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.esfocar.documentos.entity.Categoria;

@Repository 
public interface CategoriaRepository extends JpaRepository<Categoria, Integer>{

    
}
