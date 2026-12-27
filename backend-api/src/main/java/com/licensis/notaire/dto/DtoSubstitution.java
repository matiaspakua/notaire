package com.licensis.notaire.dto;
// Generated 19/04/2012 16:59:26 by Hibernate Tools 3.2.1.GA

import com.licensis.notaire.dto.interfaces.ValidDto;
import java.time.LocalDate;

/**
 * Substitution DTO. Generated originally by hbm2java.
 */
public class DtoSubstitution implements ValidDto {

    private Integer idSubstitution;
    private DtoPerson personsByFkIdSubstitute;
    private DtoPerson personsByFkIdSubstituted;
    private LocalDate dateStart;
    private LocalDate dateEnd;
    private String notes;

    public DtoSubstitution() {
    }

    public DtoSubstitution(DtoPerson personsByFkIdSubstitute, DtoPerson personsByFkIdSubstituted, LocalDate dateStart,
            LocalDate dateEnd) {
        this.personsByFkIdSubstitute = personsByFkIdSubstitute;
        this.personsByFkIdSubstituted = personsByFkIdSubstituted;
        this.dateStart = dateStart;
        this.dateEnd = dateEnd;
    }

    public DtoSubstitution(DtoPerson personsByFkIdSubstitute, DtoPerson personsByFkIdSubstituted, LocalDate dateStart,
            LocalDate dateEnd, String notes) {
        this.personsByFkIdSubstitute = personsByFkIdSubstitute;
        this.personsByFkIdSubstituted = personsByFkIdSubstituted;
        this.dateStart = dateStart;
        this.dateEnd = dateEnd;
        this.notes = notes;
    }

    public Integer getIdSubstitution() {
        return this.idSubstitution;
    }

    public void setIdSubstitution(Integer idSubstitution) {
        this.idSubstitution = idSubstitution;
    }

    public DtoPerson getPersonsByFkIdSubstitute() {
        return this.personsByFkIdSubstitute;
    }

    public void setPersonsByFkIdSubstitute(DtoPerson personsByFkIdSubstitute) {
        this.personsByFkIdSubstitute = personsByFkIdSubstitute;
    }

    public DtoPerson getPersonsByFkIdSubstituted() {
        return this.personsByFkIdSubstituted;
    }

    public void setPersonsByFkIdSubstituted(DtoPerson personsByFkIdSubstituted) {
        this.personsByFkIdSubstituted = personsByFkIdSubstituted;
    }

    public LocalDate getDateStart() {
        return this.dateStart;
    }

    public void setDateStart(LocalDate dateStart) {
        this.dateStart = dateStart;
    }

    public LocalDate getDateEnd() {
        return this.dateEnd;
    }

    public void setDateEnd(LocalDate dateEnd) {
        this.dateEnd = dateEnd;
    }

    public String getNotes() {
        return this.notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public Boolean isValid() {
        // Simplified validation without backend dependencies
        if (this.getDateStart() == null || this.getDateEnd() == null) {
            return false;
        }

        // Both the substitute and the person being substituted must exist.
        if (this.getPersonsByFkIdSubstituted() == null || this.getPersonsByFkIdSubstitute() == null) {
            return false;
        }

        if (!this.getPersonsByFkIdSubstituted().isValid() && !this.getPersonsByFkIdSubstitute().isValid()) {
            return false;
        }

        // The substitute and the person being substituted must be different people.
        if (this.getPersonsByFkIdSubstituted().getId().equals(this.getPersonsByFkIdSubstitute().getId())) {
            return false;
        }

        return true;
    }
}
