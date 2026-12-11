package com.licensis.notaire.unit.property;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.licensis.notaire.adapter.out.persistence.property.PropertyCatalogAdapter;
import com.licensis.notaire.domain.property.PropertyReferencedException;
import com.licensis.notaire.adapter.out.persistence.property.PropertyRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

/**
 * Dropping the inverse procedure collection must not drop the check that refuses to delete a
 * property a procedure still uses (issue #2348, ADR-037).
 */
@DisplayName("Property delete-in-use (issue #2348)")
class PropertyCatalogAdapterTest {

    private final PropertyRepository properties = mock(PropertyRepository.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final PropertyCatalogAdapter adapter = new PropertyCatalogAdapter(properties, entityManager);

    @SuppressWarnings("unchecked")
    private void proceduresUsing(int id, long count) {
        TypedQuery<Long> query = mock(TypedQuery.class);
        when(entityManager.createQuery(
                "SELECT COUNT(p) FROM Procedure p WHERE p.fkIdProperty.idProperty = :id", Long.class))
                .thenReturn(query);
        when(query.setParameter("id", id)).thenReturn(query);
        when(query.getSingleResult()).thenReturn(count);
    }

    @Test
    @DisplayName("a property referenced by a procedure is not deleted")
    void usedPropertyIsNotDeleted() {
        when(properties.existsById(4)).thenReturn(true);
        proceduresUsing(4, 1);

        assertThatThrownBy(() -> adapter.deleteById(4)).isInstanceOf(PropertyReferencedException.class);
        verify(properties, never()).deleteById(4);
    }

    @Test
    @DisplayName("a foreign-key violation while deleting is still a referenced-property error")
    void integrityFailureRejectsDelete() {
        when(properties.existsById(4)).thenReturn(true);
        proceduresUsing(4, 0);
        doThrow(new DataIntegrityViolationException("fk")).when(properties).flush();

        assertThatThrownBy(() -> adapter.deleteById(4)).isInstanceOf(PropertyReferencedException.class);
    }
}
