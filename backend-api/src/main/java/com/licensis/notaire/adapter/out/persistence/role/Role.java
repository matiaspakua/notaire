package com.licensis.notaire.adapter.out.persistence.role;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Persistable;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Persistence row for a role. Users point at this row. That collection is not mapped here. A role
 * that a user still holds is refused by the usage query and by the foreign key.
 */
@Entity(name = "Role")
@Table(name = "roles")
public class Role implements Serializable, Persistable<Integer> {

    private static final long serialVersionUID = 1L;
    private static final int UNASSIGNED_ID = -1;

    @Version
    @Column(name = "version")
    private int version;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer idRole;

    @Column(name = "name", unique = true, nullable = false)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "active", nullable = false)
    private boolean active;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "role_modules", joinColumns = @JoinColumn(name = "fk_id_role"))
    @Column(name = "module")
    private List<String> modulos = new ArrayList<>();

    public Role() {
    }

    @Override
    public Integer getId() {
        return idRole;
    }

    @Override
    public boolean isNew() {
        return idRole == null || idRole == UNASSIGNED_ID;
    }

    public Integer getIdRole() {
        return idRole;
    }

    public void setIdRole(Integer idRole) {
        this.idRole = idRole;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<String> getModulos() {
        return modulos;
    }

    public void setModulos(List<String> modulos) {
        this.modulos = modulos != null ? modulos : new ArrayList<>();
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }
}
