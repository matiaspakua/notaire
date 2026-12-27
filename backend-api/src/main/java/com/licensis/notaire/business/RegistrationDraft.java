package com.licensis.notaire.business;

import java.math.BigDecimal;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.io.Serializable;
import org.springframework.data.domain.Persistable;
import java.time.LocalDate;

/**
 * Registration draft of a deed on a property filed with the property
 * registry, and its registry workflow (CU82): {@code Generada},
 * {@code Presentado para inscripción}, {@code Observado}, {@code Inscripto}.
 * Deed status {@code Inscripta} is a different stored value.
 */
@Entity
@Table(name = "registration_drafts")
public class RegistrationDraft implements Serializable, Persistable<Integer> {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer idRegistrationDraft;

    @Basic(optional = false)
    @Column(name = "number")
    private int number;

    @Column(name = "operation_price")
    private BigDecimal operationPrice;

    @Basic(optional = false)
    @Column(name = "status")
    private String status;

    @Basic(optional = false)
    @Column(name = "generation_date")
    private LocalDate dateGeneration;
    @Column(name = "submission_date")
    private LocalDate dateSubmission;

    @Column(name = "registry_entry_number")
    private String registryEntryNumber;
    @Column(name = "reception_date")
    private LocalDate dateReception;

    @Column(name = "final_registration_number")
    private String finalRegistrationNumber;

    @Column(name = "registry_notes")
    private String registryNotes;
    @Column(name = "correction_date")
    private LocalDate dateCorrection;

    @JoinColumn(name = "fk_id_deed", referencedColumnName = "id", unique = true)
    @OneToOne(optional = false, fetch = FetchType.EAGER)
    private Deed fkIdDeed;

    @Basic(optional = false)
    @Column(name = "version")
    @Version
    private int version;
    @Override
    @com.fasterxml.jackson.annotation.JsonIgnore
    public Integer getId() {
        return idRegistrationDraft;
    }

    // Overrides Spring Data's default isNew(), which infers "new" from a primitive
    // @Version field being 0 -- indistinguishable from an already-persisted row that
    // was never updated, causing deleteById()/delete() to silently no-op for it.
    @Override
    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean isNew() {
        return idRegistrationDraft == null || idRegistrationDraft.equals(BusinessConstants.INVALID_OBJECT_ID);
    }


    public Integer getIdRegistrationDraft() {
        return idRegistrationDraft;
    }

    public void setIdRegistrationDraft(Integer idRegistrationDraft) {
        this.idRegistrationDraft = idRegistrationDraft;
    }

    public int getNumber() {
        return number;
    }

    public void setNumber(int number) {
        this.number = number;
    }

    public BigDecimal getOperationPrice() {
        return operationPrice;
    }

    public void setOperationPrice(BigDecimal operationPrice) {
        this.operationPrice = operationPrice;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getDateGeneration() {
        return dateGeneration;
    }

    public void setDateGeneration(LocalDate dateGeneration) {
        this.dateGeneration = dateGeneration;
    }

    public LocalDate getDateSubmission() {
        return dateSubmission;
    }

    public void setDateSubmission(LocalDate dateSubmission) {
        this.dateSubmission = dateSubmission;
    }

    public String getRegistryEntryNumber() {
        return registryEntryNumber;
    }

    public void setRegistryEntryNumber(String registryEntryNumber) {
        this.registryEntryNumber = registryEntryNumber;
    }

    public LocalDate getDateReception() {
        return dateReception;
    }

    public void setDateReception(LocalDate dateReception) {
        this.dateReception = dateReception;
    }

    public String getFinalRegistrationNumber() {
        return finalRegistrationNumber;
    }

    public void setFinalRegistrationNumber(String finalRegistrationNumber) {
        this.finalRegistrationNumber = finalRegistrationNumber;
    }

    public String getRegistryNotes() {
        return registryNotes;
    }

    public void setRegistryNotes(String registryNotes) {
        this.registryNotes = registryNotes;
    }

    public LocalDate getDateCorrection() {
        return dateCorrection;
    }

    public void setDateCorrection(LocalDate dateCorrection) {
        this.dateCorrection = dateCorrection;
    }

    public Deed getFkIdDeed() {
        return fkIdDeed;
    }

    public void setFkIdDeed(Deed fkIdDeed) {
        this.fkIdDeed = fkIdDeed;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    @Override
    public int hashCode() {
        return idRegistrationDraft != null ? idRegistrationDraft.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof RegistrationDraft other)) {
            return false;
        }
        return idRegistrationDraft != null && idRegistrationDraft.equals(other.idRegistrationDraft);
    }

    @Override
    public String toString() {
        return "RegistrationDraft[ idRegistrationDraft=" + idRegistrationDraft + " ][ number=" + number
                + " ][ status=" + status + " ]";
    }

}
