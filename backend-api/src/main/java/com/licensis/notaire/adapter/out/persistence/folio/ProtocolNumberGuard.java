package com.licensis.notaire.adapter.out.persistence.folio;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.licensis.notaire.application.port.out.folio.ProtocolNumberGuardPort;

/**
 * One lock order for every protocol-number write: notaries ascending, then the
 * folio (issue #2614, ADR-041). Persistence stays on {@link FolioCatalogPersistenceAdapter},
 * which already depends on the legacy stores. A named constraint becomes the same refusal.
 */
@Component
public class ProtocolNumberGuard implements ProtocolNumberGuardPort {

    static final String FOLIO_NUMBER_CONSTRAINT = FolioCatalogPersistenceAdapter.FOLIO_NUMBER_CONSTRAINT;
    static final String DEED_NUMBER_CONSTRAINT = FolioCatalogPersistenceAdapter.DEED_NUMBER_CONSTRAINT;

    private final FolioCatalogPersistenceAdapter folios;

    public ProtocolNumberGuard(FolioCatalogPersistenceAdapter folios) {
        this.folios = folios;
    }

    public void lockFolio(int folioId) {
        folios.lockFolio(folioId);
    }

    public void requireFreeFolio(Integer folioId) {
        folios.requireFreeFolio(folioId);
    }

    public void prepareDeedCreate(int deedNumber, Integer folioId) {
        folios.prepareDeedCreate(deedNumber, folioId);
    }

    public void prepareDeedEdit(Integer deedId, int deedNumber) {
        folios.prepareDeedEdit(deedId, deedNumber);
    }

    public void linkDeedToFolio(Integer deedId, Integer folioId) {
        folios.linkDeedToFolio(deedId, folioId);
    }

    @Override
    public void prepareFolioWrite(
            Integer folioId, int number, int year, Integer typeId, Integer notaryId, Integer deedId) {
        folios.prepareFolioWrite(folioId, number, year, typeId, notaryId, deedId);
    }

    @Override
    public void prepareFolioDelete(int folioId) {
        folios.prepareFolioDelete(folioId);
    }

    public void prepareTypeProtocolChange(int typeId, boolean auxiliary) {
        folios.prepareTypeProtocolChange(typeId, auxiliary);
    }

    public int nextAuxiliaryNumber(int folioId) {
        return folios.nextAuxiliaryNumber(folioId);
    }

    public RuntimeException translate(
            DataIntegrityViolationException ex, com.licensis.notaire.business.Folio folio) {
        return folios.translate(ex, folio);
    }

    public RuntimeException translate(
            DataIntegrityViolationException ex,
            com.licensis.notaire.business.Folio folio,
            Integer deedNumberBeingWritten) {
        return folios.translate(ex, folio, deedNumberBeingWritten);
    }

    static String constraintName(Throwable error) {
        return FolioCatalogPersistenceAdapter.constraintName(error);
    }
}
