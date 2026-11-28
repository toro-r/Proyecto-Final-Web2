package com.finanz.service;

import com.finanz.entity.Budget;
import com.finanz.entity.Category;
import com.finanz.entity.enums.TransactionType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class StatsServiceTest {

    private static Budget budget(String limite, Category category) {
        Budget b = new Budget();
        b.setLimite(new BigDecimal(limite));
        b.setCategory(category);
        return b;
    }

    private static Category category(String nombre) {
        return new Category(nombre, TransactionType.GASTO, true, "#000000");
    }

    @Test
    void monthWithoutBudgetsHasNoBudget() {
        assertNull(StatsService.monthlyBudget(List.of()));
    }

    @Test
    void globalBudgetWinsOverCategoryBudgets() {
        var budgets = List.of(
                budget("400000", category("Alimentación")),
                budget("1200000", null),
                budget("250000", category("Estudio")));
        assertEquals(new BigDecimal("1200000.00"), StatsService.monthlyBudget(budgets));
    }

    @Test
    void withoutGlobalBudgetCategoryBudgetsAreAdded() {
        var budgets = List.of(
                budget("400000.10", category("Alimentación")),
                budget("250000.20", category("Estudio")));
        assertEquals(new BigDecimal("650000.30"), StatsService.monthlyBudget(budgets));
    }
}
