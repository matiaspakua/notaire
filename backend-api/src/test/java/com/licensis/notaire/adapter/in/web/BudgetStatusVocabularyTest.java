package com.licensis.notaire.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.licensis.notaire.adapter.in.web.budget.BudgetController;
import com.licensis.notaire.adapter.out.persistence.budget.BudgetOpsAdapter;
import com.licensis.notaire.application.port.in.payment.GetBudgetSummaryUseCase;
import com.licensis.notaire.application.port.in.budget.AddBudgetItemsFromCatalogUseCase;
import com.licensis.notaire.application.usecase.budget.BudgetQueryUseCaseService;
import com.licensis.notaire.adapter.out.persistence.budget.BudgetService;
import com.licensis.notaire.application.port.in.budget.LoadBudgetItemsFromTemplateUseCase;
import com.licensis.notaire.application.usecase.budget.BudgetWriteUseCaseService;
import com.licensis.notaire.business.Budget;
import com.licensis.notaire.business.BudgetStatus;
import com.licensis.notaire.config.GlobalExceptionHandler;
import com.licensis.notaire.repository.PersonRepository;

/**
 * Issue #1346 (Owner default 2026-10-10: the stored vocabulary): a budget status is one of
 * BORRADOR, PENDIENTE, APROBADO, RECHAZADO, FACTURADO. Writes accept any letter case and store
 * the canonical code; anything else answers 400 naming the accepted values. The status search
 * matches whatever case the caller sends.
 *
 * After #1805 the controller is ports-only; canonicalization lives in {@link BudgetOpsAdapter}.
 */
@DisplayName("Budget status vocabulary (issue #1346)")
class BudgetStatusVocabularyTest {

    private final BudgetService service = mock(BudgetService.class);
    private final MockMvc mvc = build();

    private MockMvc build() {
        com.licensis.notaire.adapter.out.persistence.budget.BudgetMoneyGuard guard =
                mock(com.licensis.notaire.adapter.out.persistence.budget.BudgetMoneyGuard.class);
        when(guard.write(any(), any(java.util.function.Supplier.class))).thenAnswer(invocation -> {
            java.util.function.Supplier<?> action = invocation.getArgument(1);
            return action.get();
        });
        BudgetOpsAdapter ops = new BudgetOpsAdapter(service, mock(PersonRepository.class), guard);
        BudgetController controller = new BudgetController(
                new BudgetQueryUseCaseService(ops),
                new BudgetWriteUseCaseService(ops),
                mock(GetBudgetSummaryUseCase.class),
                mock(LoadBudgetItemsFromTemplateUseCase.class),
                mock(AddBudgetItemsFromCatalogUseCase.class));
        return standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    private static String body(String status) {
        return "{\"number\":1,\"date\":\"2026-10-10\",\"heading\":\"E\",\"status\":\"" + status + "\"}";
    }

    @Test
    @DisplayName("the vocabulary is the five stored codes, in workflow order")
    void vocabulary() {
        assertThat(BudgetStatus.values()).extracting(Enum::name)
                .containsExactly("BORRADOR", "PENDIENTE", "APROBADO", "RECHAZADO", "FACTURADO");
    }

    @Test
    @DisplayName("POST stores the canonical code whatever the letter case")
    void createNormalizesCase() throws Exception {
        when(service.create(any())).thenAnswer(inv -> {
            Budget budget = inv.getArgument(0);
            budget.setIdBudget(1);
            return budget;
        });
        mvc.perform(post("/api/v1/budgets").contentType(MediaType.APPLICATION_JSON).content(body("Pendiente")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDIENTE"));
    }

    @Test
    @DisplayName("POST with an unknown status answers 400 naming the accepted values and saves nothing")
    void createRejectsUnknown() throws Exception {
        mvc.perform(post("/api/v1/budgets").contentType(MediaType.APPLICATION_JSON).content(body("Pending")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "status: invalid value 'Pending'; accepted values: BORRADOR, PENDIENTE, APROBADO, RECHAZADO, FACTURADO"));
        verify(service, never()).create(any());
    }

    @Test
    @DisplayName("PUT stores the canonical code and rejects an unknown one")
    void updateNormalizesAndRejects() throws Exception {
        Budget existing = new Budget();
        existing.setIdBudget(5);
        existing.setStatus("BORRADOR");
        when(service.findById(5)).thenReturn(Optional.of(existing));
        when(service.update(eq(5), any())).thenAnswer(inv -> inv.getArgument(1));

        mvc.perform(put("/api/v1/budgets/5").contentType(MediaType.APPLICATION_JSON).content(body(" aprobado ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROBADO"));
        mvc.perform(put("/api/v1/budgets/5").contentType(MediaType.APPLICATION_JSON).content(body("ACTIVO")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /search?status= searches the canonical code")
    void searchNormalizes() throws Exception {
        when(service.findByStatus("PENDIENTE")).thenReturn(List.of());
        mvc.perform(get("/api/v1/budgets/search").param("status", "pendiente"))
                .andExpect(status().isOk());
        verify(service).findByStatus("PENDIENTE");
    }
}
