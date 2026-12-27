package com.licensis.notaire.repository;

import com.licensis.notaire.business.TestimonyMovement;
import com.licensis.notaire.business.Testimony;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TestimonyMovementRepository extends JpaRepository<TestimonyMovement, Integer> {

    List<TestimonyMovement> findByFkIdTestimony(Testimony testimony);

    List<TestimonyMovement> findByFkIdTestimonyIdTestimony(Integer idTestimony);

    Optional<TestimonyMovement> findTopByFkIdTestimonyIdTestimonyOrderByIdTestimonyMovementDesc(Integer idTestimony);

    List<TestimonyMovement> findByRegistered(boolean registered);

    boolean existsByFkIdTestimonyIdTestimonyAndRegisteredTrue(Integer idTestimony);

    /** Whether the testimony has any registry movement (issue #1364: then it can't be deleted). */
    boolean existsByFkIdTestimonyIdTestimony(Integer idTestimony);

    @Query("SELECT m FROM TestimonyMovement m WHERE m.dateEntry BETWEEN :startDate AND :endDate")
    List<TestimonyMovement> findByDateMovementBetween(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}
