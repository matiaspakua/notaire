package com.licensis.notaire.adapter.out.persistence.document;

import java.io.Serializable;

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
 * Persistence row for a document type. Submitted documents and procedure templates point at this
 * row. Those collections are not mapped here: deleting a type must not cascade, and usage is
 * checked through the repositories.
 */
@Entity(name = "DocumentType")
@Table(name = "document_types")
public class DocumentType implements Serializable, Persistable<Integer> {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer idDocumentType;

    @Basic(optional = false)
    @Column(name = "name")
    private String name;

    @Basic(optional = false)
    @Column(name = "expires")
    private boolean expires;

    @Column(name = "due_days")
    private Integer dueDays;

    @Basic(optional = false)
    @Column(name = "delivered_by")
    private String deliveredBy;

    @Basic(optional = false)
    @Column(name = "returned")
    private boolean returned;

    @Basic(optional = false)
    @Column(name = "enabled")
    private boolean enabled;

    @Basic(optional = false)
    @Column(name = "version")
    @Version
    private int version;

    public DocumentType() {
    }

    public DocumentType(Integer idDocumentType) {
        this.idDocumentType = idDocumentType;
    }

    public DocumentType(Integer idDocumentType, String name, boolean expires, String deliveredBy) {
        this.idDocumentType = idDocumentType;
        this.name = name;
        this.expires = expires;
        this.deliveredBy = deliveredBy;
        this.returned = false;
    }

    @Override
    public Integer getId() {
        return idDocumentType;
    }

    @Override
    public boolean isNew() {
        return idDocumentType == null || idDocumentType == -1;
    }

    public Integer getIdDocumentType() {
        return idDocumentType;
    }

    public void setIdDocumentType(Integer idDocumentType) {
        this.idDocumentType = idDocumentType;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean getExpires() {
        return expires;
    }

    public void setExpires(boolean expires) {
        this.expires = expires;
    }

    public Integer getDueDays() {
        return dueDays;
    }

    public void setDueDays(Integer dueDays) {
        this.dueDays = dueDays;
    }

    public String getDeliveredBy() {
        return deliveredBy;
    }

    public void setDeliveredBy(String deliveredBy) {
        this.deliveredBy = deliveredBy;
    }

    public boolean getReturned() {
        return returned;
    }

    public void setReturned(boolean returned) {
        this.returned = returned;
    }

    public boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    @Override
    public int hashCode() {
        return idDocumentType != null ? idDocumentType.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof DocumentType other)) {
            return false;
        }
        if (this.idDocumentType == null && other.idDocumentType != null) {
            return false;
        }
        return this.idDocumentType == null || this.idDocumentType.equals(other.idDocumentType);
    }

    @Override
    public String toString() {
        return "DocumentType[ idDocumentType=" + idDocumentType + " ][ name=" + name + " ]";
    }
}
