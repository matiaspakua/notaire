package com.licensis.notaire.adapter.out.persistence.folio;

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
 * Persistence row for a folio type (main protocol, auxiliary protocol, …). Folio types are not
 * deleted; a type is marked disabled so existing folios keep their history. The foreign key lives
 * on the folio. The inverse collection is not mapped: it was never serialized, and loading it
 * pulled every folio of the type (issue #1006).
 */
@Entity(name = "FolioType")
@Table(name = "folio_types")
public class FolioType implements Serializable, Persistable<Integer> {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer idFolioType;

    @Basic(optional = false)
    @Column(name = "name")
    private String name;

    @Column(name = "notes")
    private String notes;

    @Basic(optional = false)
    @Column(name = "enabled")
    private boolean enabled;

    @Basic(optional = false)
    @Column(name = "is_auxiliary")
    private boolean isAuxiliary;

    @Basic(optional = false)
    @Column(name = "version")
    @Version
    private int version;

    public FolioType() {
    }

    public FolioType(String name) {
        this.name = name;
    }

    public FolioType(Integer idFolioType) {
        this.idFolioType = idFolioType;
    }

    public FolioType(Integer idFolioType, String name) {
        this.idFolioType = idFolioType;
        this.name = name;
    }

    @Override
    public Integer getId() {
        return idFolioType;
    }

    @Override
    public boolean isNew() {
        return idFolioType == null || idFolioType == -1;
    }

    public Integer getIdFolioType() {
        return idFolioType;
    }

    public void setIdFolioType(Integer idFolioType) {
        this.idFolioType = idFolioType;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isIsAuxiliary() {
        return isAuxiliary;
    }

    public void setIsAuxiliary(boolean isAuxiliary) {
        this.isAuxiliary = isAuxiliary;
    }

    @Override
    public int hashCode() {
        return idFolioType != null ? idFolioType.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof FolioType other)) {
            return false;
        }
        if (this.idFolioType == null && other.idFolioType != null) {
            return false;
        }
        return this.idFolioType == null || this.idFolioType.equals(other.idFolioType);
    }

    @Override
    public String toString() {
        return "FolioType[ idFolioType=" + idFolioType + " ][ name=" + name + " ]";
    }
}
