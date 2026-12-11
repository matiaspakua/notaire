package com.licensis.notaire.adapter.out.persistence.property;

import java.io.Serializable;
import java.math.BigDecimal;

import org.springframework.data.domain.Persistable;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Persistence row for a property. Procedures point at this row. That collection is not mapped
 * here. A property that a procedure still uses is refused by the usage query and by the foreign key.
 */
@Entity(name = "Property")
@Table(name = "properties")
public class Property implements Serializable, Persistable<Integer> {

    private static final long serialVersionUID = 1L;
    private static final int UNASSIGNED_ID = -1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer idProperty;

    @Basic(optional = false)
    @Column(name = "nomenclature")
    private String cadastralDesignation;

    @Column(name = "fiscal_valuation")
    private BigDecimal fiscalAppraisal;

    @Basic(optional = false)
    @Column(name = "address")
    private String address;

    @Column(name = "notes")
    private String notes;

    @Column(name = "registration_number")
    private String registrationNumber;

    @Column(name = "registry_volume_folio")
    private String volumeFolioLandRecord;

    @Column(name = "boundaries")
    private String boundaries;

    @Basic(optional = false)
    @Column(name = "version")
    @Version
    private int version;

    public Property() {
        this.idProperty = UNASSIGNED_ID;
    }

    public Property(Integer idProperty) {
        this.idProperty = idProperty;
    }

    @Override
    public Integer getId() {
        return idProperty;
    }

    @Override
    public boolean isNew() {
        return idProperty == null || idProperty == UNASSIGNED_ID;
    }

    public Integer getIdProperty() {
        return idProperty;
    }

    public void setIdProperty(Integer idProperty) {
        this.idProperty = idProperty;
    }

    public String getCadastralDesignation() {
        return cadastralDesignation;
    }

    public void setCadastralDesignation(String cadastralDesignation) {
        this.cadastralDesignation = cadastralDesignation;
    }

    public BigDecimal getFiscalAppraisal() {
        return fiscalAppraisal;
    }

    public void setFiscalAppraisal(BigDecimal fiscalAppraisal) {
        this.fiscalAppraisal = fiscalAppraisal;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public String getVolumeFolioLandRecord() {
        return volumeFolioLandRecord;
    }

    public void setVolumeFolioLandRecord(String volumeFolioLandRecord) {
        this.volumeFolioLandRecord = volumeFolioLandRecord;
    }

    public String getBoundaries() {
        return boundaries;
    }

    public void setBoundaries(String boundaries) {
        this.boundaries = boundaries;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    @Override
    public int hashCode() {
        return idProperty != null ? idProperty.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof Property other)) {
            return false;
        }
        if (this.idProperty == null && other.idProperty != null) {
            return false;
        }
        return this.idProperty == null || this.idProperty.equals(other.idProperty);
    }

    @Override
    public String toString() {
        return "Property[ idProperty=" + idProperty + " ][ cadastralDesignation=" + cadastralDesignation + " ]";
    }
}
