package com.licensis.notaire.adapter.out.persistence.property;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PropertyRepository extends JpaRepository<Property, Integer> {

    @Query("SELECT i FROM Property i WHERE i.address LIKE %:address%")
    List<Property> findByAddressContaining(@Param("address") String address);

    @Query("SELECT i FROM Property i WHERE i.cadastralDesignation LIKE %:cadastralDesignation%")
    List<Property> findByDesignationContaining(@Param("cadastralDesignation") String designation);

    List<Property> findByCadastralDesignation(String cadastralDesignation);
}
