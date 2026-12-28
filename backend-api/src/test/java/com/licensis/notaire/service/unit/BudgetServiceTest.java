package com.licensis.notaire.service.unit;

import com.licensis.notaire.exception.ResourceNotFoundException;
import com.licensis.notaire.repository.BudgetRepository;
import com.licensis.notaire.adapter.out.persistence.budget.BudgetMoneyGuard;
import com.licensis.notaire.adapter.out.persistence.budget.BudgetService;
import com.licensis.notaire.business.Budget;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BudgetService Unit Tests")
class BudgetServiceTest {

    @Mock
    private BudgetRepository budgetRepository;

    @Mock
    private BudgetMoneyGuard budgetMoneyGuard;

    private BudgetService budgetService;

    private Budget testBudget;

    @BeforeEach
    void setUp() {
        budgetService = new BudgetService(budgetRepository, budgetMoneyGuard);
        lenient().when(budgetMoneyGuard.write(any(), any(java.util.function.Supplier.class))).thenAnswer(invocation -> {
            java.util.function.Supplier<?> action = invocation.getArgument(1);
            return action.get();
        });
        lenient().doAnswer(invocation -> {
            Runnable action = invocation.getArgument(1);
            action.run();
            return null;
        }).when(budgetMoneyGuard).deleteBudget(any(), any());
        testBudget = new Budget();
        testBudget.setIdBudget(1);
        testBudget.setNumber(1000);
        testBudget.setHeading("Sale budget");
        testBudget.setStatus("APROBADO");
    }

    @Test
    @DisplayName("Should find all budgets")
    void shouldFindAll() {
        List<Budget> budgets = new ArrayList<>();
        budgets.add(testBudget);

        when(budgetRepository.findAll()).thenReturn(budgets);

        List<Budget> result = budgetService.findAll();

        assertThat(result).isNotNull()
                .hasSize(1)
                .contains(testBudget);

        verify(budgetRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("Should return an empty list when no budgets exist")
    void shouldReturnEmptyListWhenNoBudgetsExist() {
        when(budgetRepository.findAll()).thenReturn(new ArrayList<>());

        List<Budget> result = budgetService.findAll();

        assertThat(result).isNotNull()
                .isEmpty();

        verify(budgetRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("Should find budgets with pagination")
    void shouldFindAllPaged() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Budget> page = new PageImpl<>(List.of(testBudget), pageable, 1);

        when(budgetRepository.findAll(pageable)).thenReturn(page);

        Page<Budget> result = budgetService.findAllPaged(pageable);

        assertThat(result).isNotNull()
                .hasSize(1)
                .contains(testBudget);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getPageable().getPageNumber()).isEqualTo(0);

        verify(budgetRepository, times(1)).findAll(pageable);
    }

    @Test
    @DisplayName("Should find budget by id")
    void shouldFindBudgetById() {
        when(budgetRepository.findById(1)).thenReturn(Optional.of(testBudget));

        Optional<Budget> result = budgetService.findById(1);

        assertThat(result).isPresent()
                .contains(testBudget);

        verify(budgetRepository, times(1)).findById(1);
    }

    @Test
    @DisplayName("Should return empty optional when budget not found")
    void shouldReturnEmptyOptionalWhenBudgetNotFound() {
        when(budgetRepository.findById(999)).thenReturn(Optional.empty());

        Optional<Budget> result = budgetService.findById(999);

        assertThat(result).isEmpty();

        verify(budgetRepository, times(1)).findById(999);
    }

    @Test
    @DisplayName("Should find budgets by person")
    void shouldFindBudgetsByPerson() {
        List<Budget> budgets = new ArrayList<>();
        budgets.add(testBudget);

        when(budgetRepository.findByFkIdPersonIdPerson(1))
                .thenReturn(budgets);

        List<Budget> result = budgetService.findByPerson(1);

        assertThat(result).isNotNull()
                .hasSize(1)
                .contains(testBudget);

        verify(budgetRepository, times(1)).findByFkIdPersonIdPerson(1);
    }

    @Test
    @DisplayName("Should return empty list when person has not budgets")
    void shouldReturnEmptyListWhenPersonHasNoBudgets() {
        when(budgetRepository.findByFkIdPersonIdPerson(999))
                .thenReturn(new ArrayList<>());

        List<Budget> result = budgetService.findByPerson(999);

        assertThat(result).isNotNull()
                .isEmpty();

        verify(budgetRepository, times(1)).findByFkIdPersonIdPerson(999);
    }

    @Test
    @DisplayName("Should find budgets by status")
    void shouldFindBudgetsByStatus() {
        List<Budget> budgets = new ArrayList<>();
        budgets.add(testBudget);

        when(budgetRepository.findByStatus("APROBADO"))
                .thenReturn(budgets);

        List<Budget> result = budgetService.findByStatus("APROBADO");

        assertThat(result).isNotNull()
                .hasSize(1)
                .contains(testBudget)
                .allMatch(p -> p.getStatus().equals("APROBADO"));

        verify(budgetRepository, times(1)).findByStatus("APROBADO");
    }

    @Test
    @DisplayName("Should return all budgets when status is null")
    void shouldReturnAllBudgetsWhenStatusIsNull() {
        List<Budget> budgets = new ArrayList<>();
        budgets.add(testBudget);

        when(budgetRepository.findAll()).thenReturn(budgets);

        List<Budget> result = budgetService.findByStatus(null);

        assertThat(result).isNotNull()
                .hasSize(1)
                .contains(testBudget);

        verify(budgetRepository, times(1)).findAll();
        verify(budgetRepository, never()).findByStatus(anyString());
    }

    @Test
    @DisplayName("Should return all budgets when status is blank")
    void shouldReturnAllBudgetsWhenStatusIsBlank() {
        List<Budget> budgets = new ArrayList<>();
        budgets.add(testBudget);

        when(budgetRepository.findAll()).thenReturn(budgets);

        List<Budget> result = budgetService.findByStatus("  ");

        assertThat(result).isNotNull()
                .hasSize(1)
                .contains(testBudget);

        verify(budgetRepository, times(1)).findAll();
        verify(budgetRepository, never()).findByStatus(anyString());
    }

    @Test
    @DisplayName("Should create budget with default heading")
    void shouldCreateBudgetWithDefaultHeading() {
        Budget newBudget = new Budget();
        newBudget.setHeading(null);
        newBudget.setNumber(0);

        when(budgetRepository.save(any(Budget.class)))
                .thenAnswer(inv -> {
                    Budget p = inv.getArgument(0);
                    p.setIdBudget(1);
                    return p;
                });

        Budget result = budgetService.create(newBudget);

        assertThat(result).isNotNull()
                .extracting(Budget::getHeading)
                .isEqualTo("Budget");
        assertThat(result.getNumber()).isNotEqualTo(0);

        verify(budgetRepository, times(1)).save(any(Budget.class));
    }

    @Test
    @DisplayName("Should create budget with provided heading")
    void shouldCreateBudgetWithProvidedHeading() {
        Budget newBudget = new Budget();
        newBudget.setHeading("Custom");
        newBudget.setNumber(0);

        when(budgetRepository.save(any(Budget.class)))
                .thenAnswer(inv -> {
                    Budget p = inv.getArgument(0);
                    p.setIdBudget(1);
                    return p;
                });

        Budget result = budgetService.create(newBudget);

        assertThat(result).isNotNull()
                .extracting(Budget::getHeading)
                .isEqualTo("Custom");

        verify(budgetRepository, times(1)).save(any(Budget.class));
    }

    @Test
    @DisplayName("Should generate number when creating budget")
    void shouldGenerateNumberWhenCreatingBudget() {
        Budget newBudget = new Budget();
        newBudget.setHeading("Test");
        newBudget.setNumber(0);

        when(budgetRepository.save(any(Budget.class)))
                .thenAnswer(inv -> {
                    Budget p = inv.getArgument(0);
                    p.setIdBudget(1);
                    return p;
                });

        Budget result = budgetService.create(newBudget);

        assertThat(result.getNumber()).isGreaterThan(0)
                .isLessThan(Integer.MAX_VALUE);

        verify(budgetRepository, times(1)).save(any(Budget.class));
    }

    @Test
    @DisplayName("Should update budget")
    void shouldUpdateBudget() {
        Budget updatedBudget = new Budget();
        updatedBudget.setNumber(2000);
        updatedBudget.setStatus("RECHAZADO");

        when(budgetRepository.existsById(1)).thenReturn(true);
        when(budgetRepository.save(any(Budget.class)))
                .thenReturn(updatedBudget);

        Budget result = budgetService.update(1, updatedBudget);

        assertThat(result).isNotNull()
                .extracting(Budget::getIdBudget)
                .isEqualTo(1);
        assertThat(result.getStatus()).isEqualTo("RECHAZADO");

        verify(budgetRepository, times(1)).existsById(1);
        verify(budgetRepository, times(1)).save(any(Budget.class));
    }

    @Test
    @DisplayName("Should throw exception when updating non-existent budget")
    void shouldThrowExceptionWhenUpdatingNonExistentBudget() {
        when(budgetRepository.existsById(999)).thenReturn(false);

        assertThatThrownBy(() -> budgetService.update(999, testBudget))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Budget not found");

        verify(budgetRepository, times(1)).existsById(999);
        verify(budgetRepository, never()).save(any(Budget.class));
    }

    @Test
    @DisplayName("Should delete budget")
    void shouldDeleteBudget() {
        when(budgetRepository.existsById(1)).thenReturn(true);

        budgetService.deleteById(1);

        verify(budgetRepository, times(1)).existsById(1);
        verify(budgetRepository, times(1)).deleteById(1);
    }

    @Test
    @DisplayName("Should throw exception when deleting non-existent budget")
    void shouldThrowExceptionWhenDeletingNonExistentBudget() {
        when(budgetRepository.existsById(999)).thenReturn(false);

        assertThatThrownBy(() -> budgetService.deleteById(999))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Budget not found");

        verify(budgetRepository, times(1)).existsById(999);
        verify(budgetRepository, never()).deleteById(anyInt());
    }
}
