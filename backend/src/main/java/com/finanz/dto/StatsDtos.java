package com.finanz.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class StatsDtos {

    private StatsDtos() {}

    public record CategoryShare(Long categoryId, String nombre, String color, BigDecimal total, BigDecimal porcentaje) {}

    public record MonthlyPoint(int anio, int mes, String etiqueta, BigDecimal ingresos, BigDecimal gastos,
                               BigDecimal balance) {}

    public record SummaryResponse(LocalDate desde, LocalDate hasta, BigDecimal ingresos, BigDecimal gastos,
                                  BigDecimal balance, BigDecimal tasaAhorro,
                                  List<CategoryShare> gastosPorCategoria,
                                  List<CategoryShare> ingresosPorCategoria,
                                  List<MonthlyPoint> tendencia) {}

    public record AlertResponse(BudgetDtos.AlertLevel nivel, String mensaje, Long budgetId, BigDecimal porcentaje) {}

    public record DashboardResponse(int mes, int anio, BigDecimal ingresosMes, BigDecimal gastosMes,
                                    BigDecimal balanceMes, List<AlertResponse> alertas,
                                    List<GoalDtos.GoalResponse> metas,
                                    List<TransactionDtos.TransactionResponse> recientes,
                                    List<CategoryShare> gastosPorCategoria) {}
}
