package com.licensis.notaire.unit.management;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.licensis.notaire.adapter.out.persistence.management.ManagementStatusPersistenceAdapter;
import com.licensis.notaire.business.DeedManagement;
import com.licensis.notaire.domain.management.ManagementStatusReferencedException;
import com.licensis.notaire.repository.DeedManagementRepository;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatusRepository;

/**
 * Dropping the inverse collections must not drop the check that refuses to delete a status a
 * management still uses (issue #2348, ADR-037).
 */
@DisplayName("Management status delete-in-use (issue #2348)")
class ManagementStatusPersistenceAdapterTest {

    private final ManagementStatusRepository statuses = mock(ManagementStatusRepository.class);
    private final DeedManagementRepository deedManagements = mock(DeedManagementRepository.class);
    private final ManagementStatusPersistenceAdapter adapter =
            new ManagementStatusPersistenceAdapter(statuses, deedManagements);

    @Test
    @DisplayName("a status referenced by a deed management is in use")
    void usedWhenAManagementReferencesIt() {
        when(deedManagements.findByFkIdManagementStatusIdManagementStatus(7))
                .thenReturn(List.of(new DeedManagement()));

        assertThat(adapter.isUsedByDeedManagements(7)).isTrue();
        assertThat(adapter.isUsedByDeedManagements(8)).isFalse();
    }

    @Test
    @DisplayName("a foreign-key violation while deleting is still a referenced-status error")
    void integrityFailureRejectsDelete() {
        when(statuses.existsById(7)).thenReturn(true);
        doThrow(new DataIntegrityViolationException("fk")).when(statuses).flush();

        assertThatThrownBy(() -> adapter.deleteById(7)).isInstanceOf(ManagementStatusReferencedException.class);
    }
}
