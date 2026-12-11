package com.licensis.notaire.unit;

import com.licensis.notaire.business.Concept;
import com.licensis.notaire.adapter.out.persistence.document.DocumentType;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Issue #595: no {@code @OneToMany} collection in the live entity model uses {@code EAGER}.
 */
@DisplayName("JPA OneToMany fetch types (#595)")
class JpaOneToManyFetchTypeTest {

    @Test
    @DisplayName("Concept.budgetTemplateList is LAZY")
    void conceptBudgetTemplatesAreLazy() throws Exception {
        assertLazyOneToMany(Concept.class, "budgetTemplateList");
    }

    @Test
    @DisplayName("DocumentType does not map an inverse collection (#2348)")
    void documentTypeHasNoInverseCollection() {
        assertThat(DocumentType.class.getDeclaredFields())
                .noneMatch(field -> field.isAnnotationPresent(OneToMany.class));
    }

    private static void assertLazyOneToMany(Class<?> entity, String fieldName) throws Exception {
        Field field = entity.getDeclaredField(fieldName);
        OneToMany mapping = field.getAnnotation(OneToMany.class);
        assertThat(mapping).isNotNull();
        assertThat(mapping.fetch()).isEqualTo(FetchType.LAZY);
    }
}
