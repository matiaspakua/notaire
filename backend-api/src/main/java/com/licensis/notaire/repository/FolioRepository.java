package com.licensis.notaire.repository;

import com.licensis.notaire.business.Notebook;
import com.licensis.notaire.business.Folio;
import com.licensis.notaire.business.Person;
import com.licensis.notaire.adapter.out.persistence.folio.FolioType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FolioRepository extends JpaRepository<Folio, Integer> {

    List<Folio> findByFkIdFolioType(FolioType typeFolio);

    List<Folio> findByFkIdFolioTypeIdFolioType(Integer idFolioType);

    List<Folio> findByFkIdNotaryPerson(Person notary);

    List<Folio> findByFkIdNotaryPersonIdPerson(Integer idNotary);

    boolean existsByFkIdDeedIdDeed(Integer idDeed);

    List<Folio> findAllByFkIdDeedIdDeed(Integer idDeed);

    List<Folio> findByYear(int year);

    List<Folio> findByStatus(String status);

    List<Folio> findByFkIdNotebook(Notebook notebook);

    List<Folio> findAllByIdFolioIn(List<Integer> ids);

    @Query("SELECT f FROM Folio f WHERE f.fkIdFolioType.isAuxiliary = true AND f.fkIdDeed IS NULL")
    List<Folio> findAvailableAuxiliaryFolios();

    @Query(value = "SELECT * FROM folios WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<Folio> lockById(@Param("id") Integer id);

    @Query("SELECT COUNT(f) > 0 FROM Folio f "
            + "WHERE f.number = :number AND f.fkIdNotaryPerson.idPerson = :notaryId "
            + "AND f.year = :year AND f.fkIdFolioType.isAuxiliary = :auxiliary "
            + "AND (:excludedFolioId IS NULL OR f.idFolio <> :excludedFolioId)")
    boolean existsNumberByNotaryYearAndType(
            @Param("number") int number,
            @Param("notaryId") Integer notaryId,
            @Param("year") int year,
            @Param("auxiliary") boolean auxiliary,
            @Param("excludedFolioId") Integer excludedFolioId);

    @Query("SELECT MAX(f.fkIdDeed.number) FROM Folio f "
            + "WHERE f.fkIdNotaryPerson.idPerson = :notaryId AND f.year = :year "
            + "AND f.fkIdFolioType.isAuxiliary = :auxiliary AND f.fkIdDeed IS NOT NULL "
            + "AND (:excludedDeedId IS NULL OR f.fkIdDeed.idDeed <> :excludedDeedId)")
    Optional<Integer> findMaxNumberDeedByNotaryYearAndType(
            @Param("notaryId") Integer idNotary,
            @Param("year") int year,
            @Param("auxiliary") boolean isAuxiliary,
            @Param("excludedDeedId") Integer excludedDeedId);

    @Query("SELECT COUNT(f) > 0 FROM Folio f "
            + "WHERE f.fkIdDeed.number = :number AND f.fkIdNotaryPerson.idPerson = :notaryId "
            + "AND f.year = :year AND f.fkIdFolioType.isAuxiliary = :auxiliary AND f.fkIdDeed IS NOT NULL "
            + "AND (:excludedDeedId IS NULL OR f.fkIdDeed.idDeed <> :excludedDeedId)")
    boolean existsNumberDeedByNotaryYearAndType(
            @Param("number") int number,
            @Param("notaryId") Integer idNotary,
            @Param("year") int year,
            @Param("auxiliary") boolean isAuxiliary,
            @Param("excludedDeedId") Integer excludedDeedId);
}
