package com.licensis.notaire.adapter.out.persistence.management;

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
 * Persistence row for a management status. Deed managements and history rows point at this row.
 * Those collections are not mapped here, so loading a status does not pull its history (issue #595)
 * and deleting a status does not cascade. A status that is still referenced is refused by the usage
 * port and by the foreign key.
 */
@Entity(name = "ManagementStatus")
@Table(name = "management_statuses")
public class ManagementStatus implements Serializable, Persistable<Integer> {

    private static final long serialVersionUID = 1L;
    private static final int UNASSIGNED_ID = -1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer idManagementStatus;

    @Basic(optional = false)
    @Column(name = "name")
    private String name;

    @Column(name = "notes")
    private String notes;

    @Basic(optional = false)
    @Column(name = "version")
    @Version
    private int version;

    public ManagementStatus() {
        this.idManagementStatus = UNASSIGNED_ID;
    }

    public ManagementStatus(Integer idManagementStatus) {
        this.idManagementStatus = idManagementStatus;
    }

    public ManagementStatus(Integer idManagementStatus, String name) {
        this.idManagementStatus = idManagementStatus;
        this.name = name;
    }

    @Override
    public Integer getId() {
        return idManagementStatus;
    }

    @Override
    public boolean isNew() {
        return idManagementStatus == null || idManagementStatus == UNASSIGNED_ID;
    }

    public Integer getIdManagementStatus() {
        return idManagementStatus;
    }

    public void setIdManagementStatus(Integer idManagementStatus) {
        this.idManagementStatus = idManagementStatus;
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

    @Override
    public int hashCode() {
        return idManagementStatus != null ? idManagementStatus.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof ManagementStatus other)) {
            return false;
        }
        if (this.idManagementStatus == null && other.idManagementStatus != null) {
            return false;
        }
        return this.idManagementStatus == null || this.idManagementStatus.equals(other.idManagementStatus);
    }

    @Override
    public String toString() {
        return "ManagementStatus[ idManagementStatus=" + idManagementStatus + " ][ name=" + name + " ]";
    }
}
