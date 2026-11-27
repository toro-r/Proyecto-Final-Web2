package com.finanz.service;

import com.finanz.dto.StatsDtos.*;
import com.finanz.dto.TransactionDtos.TransactionResponse;
import com.finanz.dto.stats.CategoryTotal;
import com.finanz.entity.enums.GoalStatus;
import com.finanz.entity.enums.TransactionType;
import com.finanz.exception.BusinessException;
import com.finanz.repository.TransactionRepository;
import com.finanz.util.MoneyUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class StatsService {

    private static final Locale ES = Locale.of("es", "CO");

    private final TransactionRepository transactionRepository;
    private final BudgetService budgetService;
    private final GoalService goalService;
    private final Clock clock;

    public StatsService(TransactionRepository transactionRepository, BudgetService budgetService,
                        GoalService goalService, Clock clock) {
        this.transactionRepository = transactionRepository;
        this.budgetService = budgetService;
        this.goalService = goalService;
        this.clock = clock;
    }

    /**
     * RF-08: ingresos, gastos, balance (ingresos - gastos), distribución por categoría y tendencia mensual.
     * Si no se envía periodo, se usa el mes actual.
     */
    @Transactional(readOnly = true)
    public SummaryResponse summary(Long userId, LocalDate desde, LocalDate hasta, Integer meses) {
        YearMonth actual = YearMonth.now(clock);
        LocalDate d = desde != null ? desde : actual.atDay(1);
        LocalDate h = hasta != null ? hasta : actual.atEndOfMonth();
        if (d.isAfter(h)) {
            throw new BusinessException("La fecha inicial no puede ser posterior a la final");
        }
        int nMeses = meses == null ? 6 : Math.max(1, Math.min(meses, 24));

        BigDecimal ingresos = MoneyUtils.scale(transactionRepository.sumByType(userId, TransactionType.INGRESO, d, h));
        BigDecimal gastos = MoneyUtils.scale(transactionRepository.sumByType(userId, TransactionType.GASTO, d, h));
        BigDecimal balance = ingresos.subtract(gastos);
        BigDecimal tasaAhorro = ingresos.signum() > 0 ? MoneyUtils.percentage(balance, ingresos) : MoneyUtils.scale(BigDecimal.ZERO);

        return new SummaryResponse(d, h, ingresos, gastos, balance, tasaAhorro,
                shares(transactionRepository.totalsByCategory(userId, TransactionType.GASTO, d, h), gastos),
                shares(transactionRepository.totalsByCategory(userId, TransactionType.INGRESO, d, h), ingresos),
                trend(userId, YearMonth.from(h), nMeses));
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(Long userId) {
        YearMonth ym = YearMonth.now(clock);
        LocalDate d = ym.atDay(1);
        LocalDate h = ym.atEndOfMonth();
        BigDecimal ingresos = MoneyUtils.scale(transactionRepository.sumByType(userId, TransactionType.INGRESO, d, h));
        BigDecimal gastos = MoneyUtils.scale(transactionRepository.sumByType(userId, TransactionType.GASTO, d, h));

        var metas = goalService.list(userId).stream()
                .filter(g -> g.estado() != GoalStatus.CANCELADA)
                .limit(4).toList();
        var recientes = transactionRepository.findTop5ByUserIdOrderByFechaDescIdDesc(userId).stream()
                .map(TransactionResponse::from).toList();

        return new DashboardResponse(ym.getMonthValue(), ym.getYear(), ingresos, gastos, ingresos.subtract(gastos),
                budgetService.alerts(userId, ym.getMonthValue(), ym.getYear()), metas, recientes,
                shares(transactionRepository.totalsByCategory(userId, TransactionType.GASTO, d, h), gastos));
    }

    static List<CategoryShare> shares(List<CategoryTotal> totals, BigDecimal total) {
        return totals.stream()
                .map(t -> new CategoryShare(t.categoryId(), t.nombre(), t.color(), MoneyUtils.scale(t.total()),
                        MoneyUtils.percentage(t.total(), total)))
                .toList();
    }

    private List<MonthlyPoint> trend(Long userId, YearMonth fin, int meses) {
        YearMonth inicio = fin.minusMonths(meses - 1L);
        Map<YearMonth, BigDecimal[]> acc = new LinkedHashMap<>();
        for (YearMonth m = inicio; !m.isAfter(fin); m = m.plusMonths(1)) {
            acc.put(m, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }
        for (Object[] row : transactionRepository.monthlyTotals(userId, inicio.atDay(1), fin.atEndOfMonth())) {
            YearMonth m = YearMonth.of(((Number) row[0]).intValue(), ((Number) row[1]).intValue());
            BigDecimal[] vals = acc.get(m);
            if (vals == null) continue;
            int idx = row[2] == TransactionType.INGRESO || "INGRESO".equals(String.valueOf(row[2])) ? 0 : 1;
            vals[idx] = vals[idx].add(MoneyUtils.nz((BigDecimal) row[3]));
        }
        List<MonthlyPoint> out = new ArrayList<>();
        acc.forEach((m, v) -> {
            String etiqueta = m.getMonth().getDisplayName(TextStyle.SHORT, ES).replace(".", "") + " " + m.getYear();
            BigDecimal in = MoneyUtils.scale(v[0]);
            BigDecimal out2 = MoneyUtils.scale(v[1]);
            out.add(new MonthlyPoint(m.getYear(), m.getMonthValue(), etiqueta, in, out2, in.subtract(out2)));
        });
        return out;
    }
}
