package com.licensis.notaire.repository;

import com.licensis.notaire.business.Deed;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DeedRepository extends JpaRepository<Deed, Integer> {

    List<Deed> findByNumber(Integer number);

    List<Deed> findByStatus(String status);

    /** One page of deeds in one status (issue #1340). */
    Page<Deed> findByStatus(String status, Pageable pageable);
}
