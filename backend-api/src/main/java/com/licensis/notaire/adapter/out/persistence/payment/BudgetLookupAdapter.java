package com.licensis.notaire.adapter.out.persistence.payment;

import com.licensis.notaire.application.port.out.budget.BudgetMoneyPort;
import com.licensis.notaire.application.port.out.payment.BudgetDescriptor;
import com.licensis.notaire.application.port.out.payment.BudgetLookupPort;
import com.licensis.notaire.business.Budget;
import com.licensis.notaire.business.DeedManagement;
import com.licensis.notaire.business.Item;
import com.licensis.notaire.business.Procedure;
import com.licensis.notaire.business.SubmittedDocument;
import com.licensis.notaire.domain.payment.BudgetCharges;
import com.licensis.notaire.domain.payment.BudgetMoneyState;
import com.licensis.notaire.domain.payment.ChargeLine;
import com.licensis.notaire.domain.payment.Money;
import com.licensis.notaire.domain.item.TypeItem;
import com.licensis.notaire.exception.ResourceNotFoundException;
import com.licensis.notaire.repository.BudgetRepository;
import com.licensis.notaire.repository.ProcedureRepository;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;


/**
 * Outbound adapter implementing {@link BudgetLookupPort} on top of the existing Spring
 * Data JPA repositories.
 *
 * <p>It translates the JPA {@code Budget} aggregate into the framework-free
 * {@link BudgetCharges} domain value object, which is where the {@code TypeItem}
 * classification is collapsed into the domain's discount flag. Items are read in
 * creation order (ascending id) so a compounding percentage always yields the same
 * total (issue #2616). Lazy collections are walked here, inside the caller's
 * transaction, so nothing lazily initialises later.
 */
@Component
public class BudgetLookupAdapter implements BudgetLookupPort, BudgetMoneyPort {

    private final BudgetRepository budgetRepository;
    private final ProcedureRepository procedureRepository;
    private final EntityManager entityManager;

    public BudgetLookupAdapter(BudgetRepository budgetRepository, ProcedureRepository procedureRepository) {
        this(budgetRepository, procedureRepository, null);
    }

    @Autowired
    public BudgetLookupAdapter(BudgetRepository budgetRepository, ProcedureRepository procedureRepository,
            EntityManager entityManager) {
        this.budgetRepository = budgetRepository;
        this.procedureRepository = procedureRepository;
        this.entityManager = entityManager;
    }

    @Override
    public Optional<BudgetCharges> findCharges(Integer budgetId) {
        return budgetRepository.findById(budgetId).map(this::toCharges);
    }

    @Override
    public Optional<BudgetCharges> lockCharges(Integer budgetId) {
        if (budgetId == null || budgetRepository.lockById(budgetId).isEmpty()) {
            return Optional.empty();
        }
        return findCharges(budgetId);
    }

    @Override
    public Optional<BudgetDescriptor> findDescriptor(Integer budgetId) {
        return budgetRepository.findById(budgetId).map(budget -> toDescriptor(budget, budgetId));
    }

    @Override
    public void lock(Integer budgetId) {
        budgetRepository.lockById(budgetId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found with ID: " + budgetId));
    }

    @Override
    public BudgetMoneyState read(Integer budgetId) {
        Budget budget = budgetRepository.findById(budgetId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found with ID: " + budgetId));
        if (entityManager != null) {
            entityManager.refresh(budget);
        }
        List<Item> items = itemsOf(budget);
        List<BudgetMoneyState.ItemMoney> snaps = new ArrayList<>();
        for (Item item : items) {
            snaps.add(new BudgetMoneyState.ItemMoney(
                    item.getIdItem(),
                    item.getValue(),
                    item.getPercentage(),
                    item.getType() == TypeItem.DESCUENTO));
        }
        BudgetCharges charges = toCharges(budget);
        return new BudgetMoneyState(
                budget.getIdBudget(),
                budget.getStatus(),
                budget.getPropertyAmount(),
                charges.total(),
                Money.nullToZero(budgetRepository.sumPaymentsByBudgetId(budgetId)),
                snaps);
    }

    @Override
    public long paymentCount(Integer budgetId) {
        return budgetRepository.countPaymentsByBudgetId(budgetId);
    }

    private BudgetDescriptor toDescriptor(Budget budget, Integer budgetId) {
        List<Procedure> procedures = procedureRepository.findByFkIdBudgetIdBudget(budgetId);
        DeedManagement management = procedures.isEmpty() ? null : procedures.get(0).getFkIdManagement();

        return new BudgetDescriptor(
                budget.getIdBudget(),
                budget.getNumber(),
                management != null ? management.getIdManagement() : null,
                management != null ? management.getNumber() : null,
                management != null ? management.getHeading() : null);
    }

    private BudgetCharges toCharges(Budget budget) {
        return new BudgetCharges(
                toChargeLines(itemsOf(budget)),
                budget.getPropertyAmount(),
                sumSubmittedDocumentCosts(budget));
    }

    private List<Item> itemsOf(Budget budget) {
        if (budget.getItemList() == null) {
            return List.of();
        }
        return budget.getItemList().stream()
                .sorted(Comparator.comparing(Item::getIdItem, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private static List<ChargeLine> toChargeLines(List<Item> items) {
        if (items == null) {
            return List.of();
        }
        return items.stream()
                .map(item -> new ChargeLine(
                        item.getValue(),
                        item.getPercentage(),
                        item.getType() == TypeItem.DESCUENTO))
                .toList();
    }

    private static BigDecimal sumSubmittedDocumentCosts(Budget budget) {
        if (budget.getProcedureList() == null) {
            return Money.zero();
        }
        BigDecimal total = Money.zero();
        for (Procedure procedure : budget.getProcedureList()) {
            if (procedure.getSubmittedDocumentList() == null) {
                continue;
            }
            for (SubmittedDocument document : procedure.getSubmittedDocumentList()) {
                if (document.getAmountToPay() != null) {
                    total = Money.of(total.add(document.getAmountToPay()));
                }
            }
        }
        return total;
    }
}
