package com.licensis.notaire.unit.user;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.licensis.notaire.adapter.out.persistence.role.RoleRepository;
import com.licensis.notaire.adapter.out.persistence.user.RoleCatalogPersistenceAdapter;
import com.licensis.notaire.domain.user.RoleReferencedException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

/**
 * A role that a user still holds cannot be deleted. The check is a query, not an inverse collection
 * on the role row (issue #2348, ADR-037).
 */
@DisplayName("Role delete-in-use (issue #2348)")
class RoleCatalogPersistenceAdapterTest {

    private final RoleRepository roles = mock(RoleRepository.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final RoleCatalogPersistenceAdapter adapter = new RoleCatalogPersistenceAdapter(roles, entityManager);

    @SuppressWarnings("unchecked")
    private void usersHolding(int id, long count) {
        TypedQuery<Long> query = mock(TypedQuery.class);
        when(entityManager.createQuery(
                "SELECT COUNT(u) FROM User u WHERE u.role.idRole = :id", Long.class))
                .thenReturn(query);
        when(query.setParameter("id", id)).thenReturn(query);
        when(query.getSingleResult()).thenReturn(count);
    }

    @Test
    @DisplayName("a role held by a user is not deleted")
    void usedRoleIsNotDeleted() {
        when(roles.existsById(3)).thenReturn(true);
        usersHolding(3, 1);

        assertThatThrownBy(() -> adapter.deleteById(3)).isInstanceOf(RoleReferencedException.class);
        verify(roles, never()).deleteById(3);
    }

    @Test
    @DisplayName("a foreign-key violation while deleting is still a referenced-role error")
    void integrityFailureRejectsDelete() {
        when(roles.existsById(3)).thenReturn(true);
        usersHolding(3, 0);
        doThrow(new DataIntegrityViolationException("fk")).when(roles).flush();

        assertThatThrownBy(() -> adapter.deleteById(3)).isInstanceOf(RoleReferencedException.class);
    }
}
