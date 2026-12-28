package com.licensis.notaire.domain.folio;

/**
 * Named refusals of a protocol-number write (issue #2614, ADR-041).
 */
public enum ProtocolNumberRule {
    DEED_NUMBER_TAKEN("That deed number is already used in this notary, year and protocol"),
    FOLIO_NUMBER_TAKEN("That folio number is already used in this notary, year and protocol"),
    FOLIO_TAKEN("That folio already holds a deed"),
    FOLIO_IN_USE("That folio is in use and cannot be changed or deleted");

    private final String message;

    ProtocolNumberRule(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
