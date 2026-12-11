/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.licensis.notaire.adapter.out.persistence.procedure;

import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowDefinition;
import java.io.Serializable;
import org.springframework.data.domain.Persistable;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 *
 * @author User
 */
@Entity(name = "ProcedureType")
@Table(name = "procedure_types")
@NamedQueries({
        @NamedQuery(name = "ProcedureType.findAll", query = "SELECT t FROM ProcedureType t"),
        @NamedQuery(name = "ProcedureType.findByIdProcedureType", query = "SELECT t FROM ProcedureType t WHERE t.idProcedureType = :idProcedureType"),
        @NamedQuery(name = "ProcedureType.findByIsArchived", query = "SELECT t FROM ProcedureType t WHERE t.isArchived = :isArchived"),
        @NamedQuery(name = "ProcedureType.findByIsRegistered", query = "SELECT t FROM ProcedureType t WHERE t.isRegistered = :isRegistered"),
        @NamedQuery(name = "ProcedureType.findByAssociatesProperties", query = "SELECT t FROM ProcedureType t WHERE t.associatesProperties = :associatesProperties"),
        @NamedQuery(name = "ProcedureType.findByName", query = "SELECT t FROM ProcedureType t WHERE t.name = :name")
})
public class ProcedureType implements Serializable, Persistable<Integer> {

    @Basic(optional = false)
    @Column(name = "enabled")
    private boolean enabled;
    @Basic(optional = false)
    @Column(name = "version")
    @Version
    private int version = 0;
    private static final long serialVersionUID = 1L;
    private static final int UNASSIGNED_ID = -1;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer idProcedureType;
    @Basic(optional = false)
    @Column(name = "name")
    private String name;
    @Basic(optional = false)
    @Column(name = "is_archived")
    private boolean isArchived;
    @Basic(optional = false)
    @Column(name = "is_registered")
    private boolean isRegistered;
    @Basic(optional = false)
    @Column(name = "associates_properties")
    private boolean associatesProperties;
    @Column(name = "notes")
    private String notes;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_workflow_definition_id")
    private WorkflowDefinition workflowDefinition;

    public ProcedureType() {
    }

    public ProcedureType(Integer idProcedureType) {
        this.idProcedureType = idProcedureType;
    }

    public ProcedureType(Integer idProcedureType, String name, boolean isArchived, boolean isRegistered,
            boolean associatesProperties) {
        this.idProcedureType = idProcedureType;
        this.name = name;
        this.isArchived = isArchived;
        this.isRegistered = isRegistered;
        this.associatesProperties = associatesProperties;
    }

    @Override
    public Integer getId() {
        return idProcedureType;
    }

    @Override
    public boolean isNew() {
        return idProcedureType == null || idProcedureType == UNASSIGNED_ID;
    }


    public Integer getIdProcedureType() {
        return idProcedureType;
    }

    public void setIdProcedureType(Integer idProcedureType) {
        this.idProcedureType = idProcedureType;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean getIsArchived() {
        return isArchived;
    }

    public void setIsArchived(boolean isArchived) {
        this.isArchived = isArchived;
    }

    public boolean getIsRegistered() {
        return isRegistered;
    }

    public void setIsRegistered(boolean isRegistered) {
        this.isRegistered = isRegistered;
    }

    public boolean getAssociatesProperties() {
        return associatesProperties;
    }

    public void setAssociatesProperties(boolean associatesProperties) {
        this.associatesProperties = associatesProperties;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }


    public WorkflowDefinition getWorkflowDefinition() {
        return workflowDefinition;
    }

    public void setWorkflowDefinition(WorkflowDefinition workflowDefinition) {
        this.workflowDefinition = workflowDefinition;
    }

    @Override
    public int hashCode() {
        int hash = 0;
        hash += (idProcedureType != null ? idProcedureType.hashCode() : 0);
        return hash;
    }

    @Override
    public boolean equals(Object object) {
        // TODO: Warning - this method won't work in the case the id fields are not set
        if (!(object instanceof ProcedureType)) {
            return false;
        }
        ProcedureType other = (ProcedureType) object;
        if ((this.idProcedureType == null && other.idProcedureType != null)
                || (this.idProcedureType != null && !this.idProcedureType.equals(other.idProcedureType))) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "ProcedureType[ idProcedureType=" + idProcedureType + " ]"
                + "[ name=" + name + " ]";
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
}
