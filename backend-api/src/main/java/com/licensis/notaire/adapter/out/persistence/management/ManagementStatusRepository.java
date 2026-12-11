package com.licensis.notaire.adapter.out.persistence.management;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ManagementStatusRepository extends JpaRepository<ManagementStatus, Integer> {

    Optional<ManagementStatus> findByName(String name);

    boolean existsByName(String name);

    List<ManagementStatus> findByNameContaining(String name);
}
