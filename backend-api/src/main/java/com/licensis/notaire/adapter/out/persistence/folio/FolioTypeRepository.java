package com.licensis.notaire.adapter.out.persistence.folio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface FolioTypeRepository extends JpaRepository<FolioType, Integer> {

    Optional<FolioType> findByName(String name);

    boolean existsByName(String name);

    @Query("SELECT t FROM FolioType t WHERE t.name LIKE %:name%")
    List<FolioType> findByNameContaining(@Param("name") String name);
}
