package com.esfocar.documentos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.esfocar.documentos.entity.Documento;

@Repository
public interface DocumentoRepository extends JpaRepository<Documento, Integer> {

}