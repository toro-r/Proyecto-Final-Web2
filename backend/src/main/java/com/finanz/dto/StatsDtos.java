package com.finanz.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class StatsDtos {

    private StatsDtos() {}

    public record CategoryShare(Long categoryId, String nombre, String color, BigDecimal total, BigDecimal porcentaje) {}

    /**
     * presupuesto: límite de gasto del mes. Es el presupuesto global si existe; si no, la suma de los
     * presupuestos por categoría; null si el mes no tiene presupuestos.
     */
    public record MonthlyPoint(int anio, int mes, String etiqueta, BigDecimal ingresos, BigDecimal gastos,
                               BigDecimal balance, BigDecimal presupuesto) {}

    /**
     * Gasto de una categoría en el periodo frente a su presupuesto. limite = suma de los presupuestos mensuales
     * de esa categoría en los meses del periodo; gastado = gasto de la categoría entre desde y hasta.
     */
    public record CategoryBudget(Long categoryId, String nombre, String color, BigDecimal limite,
                                 BigDecimal gastado, BigDecimal disponible, BigDecimal porcentaje,
                                 BudgetDtos.AlertLevel estadoAlerta) {}

    public record SummaryResponse(LocalDate desde, LocalDate hasta, BigDecimal ingresos, BigDecimal gastos,
                                  BigDecimal balance, BigDecimal tasaAhorro,
                                  List<CategoryShare> gastosPorCategoria,
                                  List<CategoryShare> ingresosPorCategoria,
                                  List<MonthlyPoint> tendencia,
                                  List<CategoryBudget> presupuestoPorCategoria) {}

    public record AlertResponse(BudgetDtos.AlertLevel nivel, String mensaje, Long budgetId, BigDecimal porcentaje) {}

    public record DashboardResponse(int mes, int anio, BigDecimal ingresosMes, BigDecimal gastosMes,
                                    BigDecimal balanceMes, List<AlertResponse> alertas,
                                    List<GoalDtos.GoalResponse> metas,
                                    List<TransactionDtos.TransactionResponse> recientes,
                                    List<CategoryShare> gastosPorCategoria) {}
}
