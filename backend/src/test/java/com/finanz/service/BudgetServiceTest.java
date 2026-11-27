package com.finanz.service;

import com.finanz.dto.BudgetDtos.AlertLevel;
import com.finanz.dto.BudgetDtos.BudgetRequest;
import com.finanz.entity.Budget;
import com.finanz.entity.Category;
import com.finanz.entity.User;
import com.finanz.entity.enums.TransactionType;
import com.finanz.exception.BusinessException;
import com.finanz.repository.BudgetRepository;
import com.finanz.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BudgetServiceTest {

    @Mock BudgetRepository budgetRepository;
    @Mock TransactionRepository transactionRepository;
    @Mock CategoryService categoryService;
    @Mock UserService userService;
    @InjectMocks BudgetService service;

    private User user;
    private Category alimentacion;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUmbralAlerta(80);
        alimentacion = new Category("Alimentación", TransactionType.GASTO, true, "#F97316");
        alimentacion.setId(10L);
    }

    private Budget budget(Category c, String limite) {
        Budget b = new Budget();
        b.setId(5L);
        b.setUser(user);
        b.setCategory(c);
        b.setPeriodoMes(11);
        b.setPeriodoAnio(2026);
        b.setLimite(new BigDecimal(limite));
        return b;
    }

    @Test
    void comparesCategoryExpensesOfSamePeriodAgainstLimit() {
        when(transactionRepository.sumExpensesByCategory(1L, 10L, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("260000"));

        var res = service.toResponse(budget(alimentacion, "400000"), 80);

        assertThat(res.gastado()).isEqualByComparingTo("260000.00");
        assertThat(res.disponible()).isEqualByComparingTo("140000.00");
        assertThat(res.porcentaje()).isEqualByComparingTo("65.00");
        assertThat(res.estadoAlerta()).isEqualTo(AlertLevel.OK);
    }

    @Test
    void globalBudgetUsesAllExpensesOfMonth() {
        when(transactionRepository.sumByType(eq(1L), eq(TransactionType.GASTO), any(), any()))
                .thenReturn(new BigDecimal("1300000"));

        var res = service.toResponse(budget(null, "1200000"), 80);

        assertThat(res.global()).isTrue();
        assertThat(res.disponible()).isEqualByComparingTo("-100000");
        assertThat(res.estadoAlerta()).isEqualTo(AlertLevel.EXCEDIDO);
    }

    @Test
    void alertLevelRespectsConfigurableThreshold() {
        assertThat(BudgetService.alertLevel(new BigDecimal("79.99"), 80)).isEqualTo(AlertLevel.OK);
        assertThat(BudgetService.alertLevel(new BigDecimal("80.00"), 80)).isEqualTo(AlertLevel.ADVERTENCIA);
        assertThat(BudgetService.alertLevel(new BigDecimal("60.00"), 50)).isEqualTo(AlertLevel.ADVERTENCIA);
        assertThat(BudgetService.alertLevel(new BigDecimal("100.00"), 80)).isEqualTo(AlertLevel.EXCEDIDO);
    }

    @Test
    void alertsOnlyIncludeBudgetsOverThreshold() {
        when(userService.getEntity(1L)).thenReturn(user);
        when(budgetRepository.findByUserIdAndPeriodoAnioAndPeriodoMes(1L, 2026, 11))
                .thenReturn(List.of(budget(alimentacion, "100000")));
        when(transactionRepository.sumExpensesByCategory(eq(1L), eq(10L), any(), any()))
                .thenReturn(new BigDecimal("85000"));

        var alerts = service.alerts(1L, 11, 2026);

        assertThat(alerts).hasSize(1);
        assertThat(alerts.get(0).nivel()).isEqualTo(AlertLevel.ADVERTENCIA);
        assertThat(alerts.get(0).mensaje()).contains("85%").contains("Alimentación");
    }

    @Test
    void rejectsBudgetForIncomeCategory() {
        Category salario = new Category("Salario", TransactionType.INGRESO, true, "#16A34A");
        salario.setId(20L);
        when(userService.getEntity(1L)).thenReturn(user);
        when(categoryService.getUsable(1L, 20L)).thenReturn(salario);

        assertThatThrownBy(() -> service.create(1L, new BudgetRequest(11, 2026, new BigDecimal("100"), 20L)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("categorías de gasto");
    }

    @Test
    void rejectsDuplicatedBudgetForSameCategoryAndPeriod() {
        when(userService.getEntity(1L)).thenReturn(user);
        when(categoryService.getUsable(1L, 10L)).thenReturn(alimentacion);
        when(budgetRepository.existsByUserIdAndPeriodoAnioAndPeriodoMesAndCategoryId(1L, 2026, 11, 10L)).thenReturn(true);

        assertThatThrownBy(() -> service.create(1L, new BudgetRequest(11, 2026, new BigDecimal("100"), 10L)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Ya existe");
    }
}
