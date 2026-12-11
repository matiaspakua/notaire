package com.licensis.notaire.adapter.out.persistence.document;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentTypeRepository extends JpaRepository<DocumentType, Integer> {

    Optional<DocumentType> findByName(String name);

    boolean existsByName(String name);

    List<DocumentType> findByNameContaining(String name);
}
