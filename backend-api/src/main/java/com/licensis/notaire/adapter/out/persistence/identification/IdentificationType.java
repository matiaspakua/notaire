package com.licensis.notaire.adapter.out.persistence.identification;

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
import jakarta.validation.constraints.NotBlank;

/**
 * Persistence row for an identification type. The people who use it are not a collection on this
 * row: the foreign key lives on the person, and deletion is refused while anyone still uses the type.
 * The entity name stays {@code IdentificationType} so existing queries keep resolving.
 */
@Entity(name = "IdentificationType")
@Table(name = "identification_types")
public class IdentificationType implements Serializable, Persistable<Integer> {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer idIdentificationType;

    @Basic(optional = false)
    @Column(name = "name")
    @NotBlank
    private String name;

    // Column is NOT NULL. Map it so inserts populate it
    // (previously missing → "null value in column characters" 500 on create).
    @Column(name = "characters")
    private String characters;

    @Basic(optional = false)
    @Column(name = "version")
    @Version
    private int version;

    public IdentificationType() {
    }

    public IdentificationType(Integer idIdentificationType) {
        this.idIdentificationType = idIdentificationType;
    }

    public IdentificationType(Integer idIdentificationType, String name) {
        this.idIdentificationType = idIdentificationType;
        this.name = name;
    }

    @Override
    public Integer getId() {
        return idIdentificationType;
    }

    @Override
    public boolean isNew() {
        return idIdentificationType == null || idIdentificationType == -1;
    }

    public Integer getIdIdentificationType() {
        return idIdentificationType;
    }

    public void setIdIdentificationType(Integer idIdentificationType) {
        this.idIdentificationType = idIdentificationType;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCharacters() {
        return characters;
    }

    public void setCharacters(String characters) {
        this.characters = characters;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    @Override
    public int hashCode() {
        return idIdentificationType != null ? idIdentificationType.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof IdentificationType other)) {
            return false;
        }
        if (this.idIdentificationType == null && other.idIdentificationType != null) {
            return false;
        }
        return this.idIdentificationType == null || this.idIdentificationType.equals(other.idIdentificationType);
    }

    @Override
    public String toString() {
        return "IdentificationType[ idIdentificationType=" + idIdentificationType + " ][ name=" + name + " ]";
    }
}
