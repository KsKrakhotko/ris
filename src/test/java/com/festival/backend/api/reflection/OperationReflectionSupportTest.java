package com.festival.backend.api.reflection;

import com.festival.backend.api.FestivalController;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OperationReflectionSupportTest {

    @Test
    void readsDocumentedOperationsViaReflection() {
        assertThat(OperationReflectionSupport.documentedOperations(FestivalController.class))
                .isNotEmpty()
                .anyMatch(s -> s.contains("Публичный список"));
    }
}
