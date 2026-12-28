package com.licensis.notaire.application.port.out.folio;

/**
 * Locks and checks protocol numbers before a folio write (issue #2614).
 * The name is what the architecture test looks for on every writer.
 */
public interface ProtocolNumberGuardPort {

    void prepareFolioWrite(
            Integer folioId,
            int number,
            int year,
            Integer typeId,
            Integer notaryId,
            Integer deedId);

    void prepareFolioDelete(int folioId);
}
