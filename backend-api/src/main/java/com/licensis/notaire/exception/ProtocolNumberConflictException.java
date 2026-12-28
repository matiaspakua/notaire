package com.licensis.notaire.exception;

import com.licensis.notaire.domain.folio.ProtocolNumberRule;

/**
 * A protocol-number rule refused the write (issue #2614). Answers 409 with the
 * rule and the numbering fields. The message names the number or folio and
 * carries no person name or deed text.
 */
public class ProtocolNumberConflictException extends NotaireException {

    private final ProtocolNumberRule rule;
    private final Integer number;
    private final Integer notaryId;
    private final Integer year;
    private final String protocol;

    public ProtocolNumberConflictException(
            ProtocolNumberRule rule, Integer number, Integer notaryId, Integer year, boolean auxiliary) {
        this(rule, number, notaryId, year, auxiliary ? "auxiliary" : "principal");
    }

    /**
     * A refusal whose protocol is unknown leaves that field out, as it does for
     * any other numbering field it does not know (issue #2614, scenario 18).
     */
    public ProtocolNumberConflictException(
            ProtocolNumberRule rule, Integer number, Integer notaryId, Integer year, String protocol) {
        super(409, rule.message() + (number == null ? "" : " (" + number + ")"));
        this.rule = rule;
        this.number = number;
        this.notaryId = notaryId;
        this.year = year;
        this.protocol = protocol;
    }

    public ProtocolNumberRule getRule() {
        return rule;
    }

    public Integer getNumber() {
        return number;
    }

    public Integer getNotaryId() {
        return notaryId;
    }

    public Integer getYear() {
        return year;
    }

    public String getProtocol() {
        return protocol;
    }
}
