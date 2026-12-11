package com.licensis.notaire.adapter.out.persistence.identification;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IdentificationTypeRepository extends JpaRepository<IdentificationType, Integer> {

    Optional<IdentificationType> findByName(String name);

    boolean existsByName(String name);
}
