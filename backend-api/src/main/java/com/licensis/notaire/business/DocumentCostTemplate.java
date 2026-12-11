package com.licensis.notaire.business;

import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureType;

import com.licensis.notaire.adapter.out.persistence.document.DocumentType;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.io.Serializable;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.util.Objects;

/**
 * CU27/CU39 - Expected cost (fixed or variable) of a document type inside
 * the budget template of a procedure type.
 */
@Entity
@Table(name = "document_cost_templates")
public class DocumentCostTemplate implements Serializable, Persistable<DocumentCostTemplatePK> {

    private static final long serialVersionUID = 1L;

    @EmbeddedId
    private DocumentCostTemplatePK documentCostTemplatePK;

    @JoinColumn(name = "fk_id_procedure_type", referencedColumnName = "id", insertable = false, updatable = false)
    @ManyToOne(optional = false)
    private ProcedureType procedureType;

    @JoinColumn(name = "fk_id_document_type", referencedColumnName = "id", insertable = false, updatable = false)
    @ManyToOne(optional = false)
    private DocumentType documentType;

    @Column(name = "fixed_amount")
    private BigDecimal fixedAmount;

    @Column(name = "variable_percentage")
    private BigDecimal variablePercentage;

    @Basic(optional = false)
    @Column(name = "version")
    @Version
    private int version = 0;
    @Transient
    private boolean isNewEntity = true;

    // Sets by Spring Data JPA's isNew() default heuristic for entities whose @EmbeddedId
    // is client-assigned (never null), so id-nullness cannot signal "new" the way it does
    // for @GeneratedValue entities. A transient flag flipped by these lifecycle callbacks
    // is the correct, standard Spring Data pattern for this case.
    @PrePersist
    @PostLoad
    void markNotNew() {
        this.isNewEntity = false;
    }

    @Override
    @com.fasterxml.jackson.annotation.JsonIgnore
    public DocumentCostTemplatePK getId() {
        return documentCostTemplatePK;
    }

    @Override
    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean isNew() {
        return isNewEntity;
    }


    public DocumentCostTemplate() {
    }

    public DocumentCostTemplate(int fkIdProcedureType, int fkIdDocumentType) {
        this.documentCostTemplatePK = new DocumentCostTemplatePK(fkIdProcedureType, fkIdDocumentType);
    }

    public DocumentCostTemplatePK getDocumentCostTemplatePK() {
        return documentCostTemplatePK;
    }

    public void setDocumentCostTemplatePK(DocumentCostTemplatePK documentCostTemplatePK) {
        this.documentCostTemplatePK = documentCostTemplatePK;
    }

    public ProcedureType getProcedureType() {
        return procedureType;
    }

    public void setProcedureType(ProcedureType procedureType) {
        this.procedureType = procedureType;
    }

    public DocumentType getDocumentType() {
        return documentType;
    }

    public void setDocumentType(DocumentType documentType) {
        this.documentType = documentType;
    }

    public BigDecimal getFixedAmount() {
        return fixedAmount;
    }

    public void setFixedAmount(BigDecimal fixedAmount) {
        this.fixedAmount = fixedAmount;
    }

    public BigDecimal getVariablePercentage() {
        return variablePercentage;
    }

    public void setVariablePercentage(BigDecimal variablePercentage) {
        this.variablePercentage = variablePercentage;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(documentCostTemplatePK);
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof DocumentCostTemplate other)) {
            return false;
        }
        return Objects.equals(this.documentCostTemplatePK, other.documentCostTemplatePK);
    }

    @Override
    @JsonIgnore
    public String toString() {
        return "DocumentCostTemplate[ documentCostTemplateKey=" + documentCostTemplatePK + " ]";
    }
}
