package com.licensis.notaire.unit.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.licensis.notaire.adapter.out.persistence.document.DocumentTypePersistenceAdapter;
import com.licensis.notaire.business.ProcedureTemplate;
import com.licensis.notaire.domain.document.DocumentTypeReferencedException;
import com.licensis.notaire.adapter.out.persistence.document.DocumentTypeRepository;
import com.licensis.notaire.repository.ProcedureTemplateRepository;
import com.licensis.notaire.repository.SubmittedDocumentRepository;

/**
 * Inverse collections are not mapped. Deleting a type that templates or submitted documents still
 * use is still rejected (issue #2348, ADR-037).
 */
@DisplayName("Document type delete-in-use (issue #2348)")
class DocumentTypePersistenceAdapterTest {

    private final DocumentTypeRepository types = mock(DocumentTypeRepository.class);
    private final ProcedureTemplateRepository templates = mock(ProcedureTemplateRepository.class);
    private final SubmittedDocumentRepository documents = mock(SubmittedDocumentRepository.class);
    private final DocumentTypePersistenceAdapter adapter =
            new DocumentTypePersistenceAdapter(types, templates, documents);

    @Test
    @DisplayName("a type used by a procedure template or a submitted document is in use")
    void usedWhenReferenced() {
        when(templates.findByDocumentTypeIdDocumentType(4)).thenReturn(List.of(new ProcedureTemplate()));
        when(documents.existsByDocumentTypeIdDocumentType(5)).thenReturn(true);

        assertThat(adapter.isInUse(4)).isTrue();
        assertThat(adapter.isInUse(5)).isTrue();
        assertThat(adapter.isInUse(6)).isFalse();
    }

    @Test
    @DisplayName("a foreign-key violation while deleting is still a referenced-type error")
    void integrityFailureRejectsDelete() {
        when(types.existsById(4)).thenReturn(true);
        doThrow(new DataIntegrityViolationException("fk")).when(types).flush();

        assertThatThrownBy(() -> adapter.deleteById(4)).isInstanceOf(DocumentTypeReferencedException.class);
    }
}
