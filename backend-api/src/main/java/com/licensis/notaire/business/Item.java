/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.licensis.notaire.business;

import java.math.BigDecimal;

import com.licensis.notaire.domain.item.TypeItem;
import java.io.Serializable;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.xml.bind.annotation.XmlRootElement;
import org.springframework.data.domain.Persistable;

/**
 * Class that presents the items that can be associated with budgets.
 *
 * @author juanca
 */
@Entity
@Table(name = "items")
@XmlRootElement
@NamedQueries(
        {
            @NamedQuery(name = "Item.findAll", query = "SELECT i FROM Item i"),
            @NamedQuery(name = "Item.findByIdItem", query = "SELECT i FROM Item i WHERE i.idItem = :idItem"),
            @NamedQuery(name = "Item.findByValue", query = "SELECT i FROM Item i WHERE i.value = :value"),
            @NamedQuery(name = "Item.findByPercentage", query = "SELECT i FROM Item i WHERE i.percentage = :percentage"),
            @NamedQuery(name = "Item.findByBudget", query = "SELECT i FROM Item i WHERE i.fkIdBudget.idBudget = :idBudget")
        })
public class Item implements Serializable, Persistable<Integer>
{

    @Basic(optional = false)
    @Column(name = "fixed_concept")
    private boolean fixedConcept;
    @Basic(optional = false)
    @Column(name = "version")
    @Version
    private int version = 0;
    @Basic(optional = false)
    @Column(name = "amount")
    private BigDecimal value;
    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer idItem;
    @Basic(optional = false)
    @Column(name = "name")
    private String name;
    @Column(name = "percentage")
    private Integer percentage;
    @Column(name = "notes")
    private String notes;
    @Column(name = "item_type")
    @Enumerated(EnumType.STRING)
    private TypeItem type = TypeItem.NORMAL;
    @Column(name = "reason")
    private String reason;
    @JoinColumn(name = "fk_id_budget", referencedColumnName = "id")
    @ManyToOne(fetch = FetchType.EAGER)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Budget fkIdBudget;

    /**
     * Default constructor. Initializes the id from
     * {@link BusinessConstants#INVALID_OBJECT_ID}.
     */
    public Item()
    {
        this.idItem = BusinessConstants.INVALID_OBJECT_ID;
    }

    public Item(Integer idItem)
    {
        this.idItem = idItem;
    }

    public Item(Integer idItem, String name, BigDecimal value)
    {
        this.idItem = idItem;
        this.name = name;
        this.value = value;
    }

    public Integer getIdItem()
    {
        return idItem;
    }

    public void setIdItem(Integer idItem)
    {
        this.idItem = idItem;
    }

    @Override
    public Integer getId()
    {
        return idItem;
    }

    // Overrides Spring Data's default isNew(), which infers "new" from a primitive
    // @Version field being 0 — indistinguishable from an already-persisted row that
    // was never updated, causing deleteById()/delete() to silently no-op for it.
    @Override
    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean isNew()
    {
        return idItem == null || idItem.equals(BusinessConstants.INVALID_OBJECT_ID);
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public Integer getPercentage()
    {
        return percentage;
    }

    public void setPercentage(Integer percentage)
    {
        this.percentage = percentage;
    }

    public String getNotes()
    {
        return notes;
    }

    public void setNotes(String notes)
    {
        this.notes = notes;
    }

    public Budget getFkIdBudget()
    {
        return fkIdBudget;
    }

    public Integer budgetId()
    {
        return fkIdBudget == null ? null : fkIdBudget.getIdBudget();
    }

    /**
     * Budget.items cascades ALL, so a deleted item still held by that collection is
     * written back unless it is detached first (issue #2616).
     */
    public void detachFromBudget()
    {
        if (fkIdBudget != null && fkIdBudget.getItemList() != null) {
            fkIdBudget.getItemList().remove(this);
        }
        fkIdBudget = null;
    }

    public void setFkIdBudget(Budget fkIdBudget)
    {
        this.fkIdBudget = fkIdBudget;
    }

    public TypeItem getType()
    {
        return type;
    }

    public void setType(TypeItem type)
    {
        this.type = type;
    }

    public String getReason()
    {
        return reason;
    }

    public void setReason(String reason)
    {
        this.reason = reason;
    }





    @Override
    public int hashCode()
    {
        int hash = 0;
        hash += (idItem != null ? idItem.hashCode() : 0);
        return hash;
    }

    @Override
    public boolean equals(Object object)
    {
        // TODO: Warning - this method won't work in the case the id fields are not set
        if (!(object instanceof Item))
        {
            return false;
        }
        Item other = (Item) object;
        if ((this.idItem == null && other.idItem != null) || (this.idItem != null && !this.idItem.equals(other.idItem)))
        {
            return false;
        }
        return true;
    }

    @Override
    public String toString()
    {
        return "Item[ idItem=" + idItem + " ]"
                + "[ name=" + name + " ]";
    }

    public int getVersion()
    {
        return version;
    }

    public void setVersion(int version)
    {
        this.version = version;
    }

    public BigDecimal getValue()
    {
        return value;
    }

    public void setValue(BigDecimal value)
    {
        this.value = value;
    }

    public boolean isFixed()
    {
        return fixedConcept;
    }

    public void setFixedConcept(boolean fixedConcept)
    {
        this.fixedConcept = fixedConcept;
    }
}
