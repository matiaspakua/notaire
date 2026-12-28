package com.licensis.notaire.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

import com.licensis.notaire.adapter.in.web.support.ErrorResponses;
import com.licensis.notaire.domain.folio.ProtocolNumberRule;
import com.licensis.notaire.exception.ProtocolNumberConflictException;
import java.sql.SQLException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Other database errors keep their present answer. Issue #2614, scenario 18.
 */
class GlobalExceptionHandlerProtocolNumberTest {

    @RestController
    static class ProbeController {
        @PostMapping("/unique")
        void unique() {
            throw new DuplicateKeyException("duplicate key", new SQLException("unique", "23505"));
        }

        @PostMapping("/foreign-key")
        void foreignKey() {
            throw new DataIntegrityViolationException("fk", new SQLException("fk", "23503"));
        }

        @PostMapping("/unknown-number")
        void unknownNumber() {
            throw new ProtocolNumberConflictException(
                    ProtocolNumberRule.FOLIO_NUMBER_TAKEN, null, null, null, false);
        }
    }

    private final MockMvc mvc = standaloneSetup(new ProbeController())
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    @DisplayName("anotherUniqueViolationStillAnswersThePresentDuplicateBody")
    void anotherUniqueViolationStillAnswersThePresentDuplicateBody() throws Exception {
        mvc.perform(post("/unique"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(ErrorResponses.DUPLICATE_MESSAGE))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("aForeignKeyErrorStillAnswersThePresentConstraintBody")
    void aForeignKeyErrorStillAnswersThePresentConstraintBody() throws Exception {
        mvc.perform(post("/foreign-key"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(ErrorResponses.CONSTRAINT_MESSAGE))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("anUnknownFieldIsLeftOutNotWrittenAsZero")
    void anUnknownFieldIsLeftOutNotWrittenAsZero() throws Exception {
        mvc.perform(post("/unknown-number"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.details.rule").value("FOLIO_NUMBER_TAKEN"))
                .andExpect(jsonPath("$.details.number").doesNotExist())
                .andExpect(jsonPath("$.details.notaryId").doesNotExist())
                .andExpect(jsonPath("$.details.year").doesNotExist());
    }
}
