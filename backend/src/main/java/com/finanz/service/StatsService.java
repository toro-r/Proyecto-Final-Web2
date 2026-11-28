package com.finanz.service;

import com.finanz.dto.StatsDtos.*;
import com.finanz.dto.TransactionDtos.TransactionResponse;
import com.finanz.dto.stats.CategoryTotal;
import com.finanz.entity.Budget;
import com.finanz.entity.Category;
import com.finanz.entity.enums.GoalStatus;
import com.finanz.entity.enums.TransactionType;
import com.finanz.exception.BusinessException;
import com.finanz.repository.BudgetRepository;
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
    private static final int MAX_TREND_MONTHS = 24;

    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private final BudgetService budgetService;
    private final GoalService goalService;
    private final UserService userService;
    private final Clock clock;

    public StatsService(TransactionRepository transactionRepository, BudgetRepository budgetRepository,
                        BudgetService budgetService, GoalService goalService, UserService userService,
                        Clock clock) {
        this.transactionRepository = transactionRepository;
        this.budgetRepository = budgetRepository;
        this.budgetService = budgetService;
        this.goalService = goalService;
        this.userService = userService;
        this.clock = clock;
    }

    /**
     * RF-08: ingresos, gastos, balance (ingresos - gastos), distribución por categoría y detalle mensual
     * (presupuesto, ingresos y gastos) de los meses que abarca el periodo. Si no se envía periodo, se usa el mes actual.
     */
    @Transactional(readOnly = true)
    public SummaryResponse summary(Long userId, LocalDate desde, LocalDate hasta) {
        YearMonth actual = YearMonth.now(clock);
        LocalDate d = desde != null ? desde : actual.atDay(1);
        LocalDate h = hasta != null ? hasta : actual.atEndOfMonth();
        if (d.isAfter(h)) {
            throw new BusinessException("La fecha inicial no puede ser posterior a la final");
        }

        BigDecimal ingresos = MoneyUtils.scale(transactionRepository.sumByType(userId, TransactionType.INGRESO, d, h));
        BigDecimal gastos = MoneyUtils.scale(transactionRepository.sumByType(userId, TransactionType.GASTO, d, h));
        BigDecimal balance = ingresos.subtract(gastos);
        BigDecimal tasaAhorro = ingresos.signum() > 0 ? MoneyUtils.percentage(balance, ingresos) : MoneyUtils.scale(BigDecimal.ZERO);

        return new SummaryResponse(d, h, ingresos, gastos, balance, tasaAhorro,
                shares(transactionRepository.totalsByCategory(userId, TransactionType.GASTO, d, h), gastos),
                shares(transactionRepository.totalsByCategory(userId, TransactionType.INGRESO, d, h), ingresos),
                trend(userId, d, h),
                budgetByCategory(userId, d, h));
    }

    /**
     * RF-06 en Estadísticas: por cada categoría con presupuesto en los meses del periodo, compara su gasto con la
     * suma de sus presupuestos. Regla de negocio: el gasto se compara con el presupuesto del MISMO periodo, así que
     * solo se cuenta el gasto de los meses en que la categoría tiene presupuesto (recortado a desde/hasta).
     * Usa el mismo umbral de alerta del usuario que la pantalla de Presupuestos.
     */
    private List<CategoryBudget> budgetByCategory(Long userId, LocalDate desde, LocalDate hasta) {
        YearMonth fin = YearMonth.from(hasta);
        YearMonth inicio = YearMonth.from(desde);
        if (inicio.plusMonths(MAX_TREND_MONTHS - 1L).isBefore(fin)) {
            inicio = fin.minusMonths(MAX_TREND_MONTHS - 1L);
        }
        Map<Long, Category> categorias = new LinkedHashMap<>();
        Map<Long, BigDecimal> limites = new HashMap<>();
        Map<Long, BigDecimal> gastos = new HashMap<>();
        for (YearMonth m = inicio; !m.isAfter(fin); m = m.plusMonths(1)) {
            // Parte del mes que cae dentro del filtro (un periodo personalizado puede cortar el mes)
            LocalDate d = m.atDay(1).isBefore(desde) ? desde : m.atDay(1);
            LocalDate h = m.atEndOfMonth().isAfter(hasta) ? hasta : m.atEndOfMonth();
            for (Budget b : budgetRepository.findByUserIdAndPeriodoAnioAndPeriodoMes(userId, m.getYear(), m.getMonthValue())) {
                if (b.getCategory() == null) continue; // el global se ve en la gráfica mensual
                Long catId = b.getCategory().getId();
                categorias.putIfAbsent(catId, b.getCategory());
                limites.merge(catId, b.getLimite(), BigDecimal::add);
                gastos.merge(catId, MoneyUtils.nz(transactionRepository.sumExpensesByCategory(userId, catId, d, h)),
                        BigDecimal::add);
            }
        }
        int umbral = userService.getEntity(userId).getUmbralAlerta();
        return categorias.values().stream()
                .map(c -> {
                    BigDecimal limite = MoneyUtils.scale(limites.get(c.getId()));
                    BigDecimal gastado = MoneyUtils.scale(gastos.get(c.getId()));
                    BigDecimal porcentaje = MoneyUtils.percentage(gastado, limite);
                    return new CategoryBudget(c.getId(), c.getNombre(), c.getColor(), limite, gastado,
                            limite.subtract(gastado), porcentaje, BudgetService.alertLevel(porcentaje, umbral));
                })
                .sorted(Comparator.comparing(CategoryBudget::nombre))
                .toList();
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

    /**
     * Un punto por cada mes del periodo filtrado. Ingresos y gastos respetan las fechas exactas del filtro
     * (un periodo personalizado puede empezar o terminar a mitad de mes); el presupuesto es el del mes.
     * Si el periodo abarca más de MAX_TREND_MONTHS, se muestran los últimos MAX_TREND_MONTHS meses.
     */
    private List<MonthlyPoint> trend(Long userId, LocalDate desde, LocalDate hasta) {
        YearMonth fin = YearMonth.from(hasta);
        YearMonth inicio = YearMonth.from(desde);
        if (inicio.plusMonths(MAX_TREND_MONTHS - 1L).isBefore(fin)) {
            inicio = fin.minusMonths(MAX_TREND_MONTHS - 1L);
            desde = inicio.atDay(1);
        }
        Map<YearMonth, BigDecimal[]> acc = new LinkedHashMap<>();
        for (YearMonth m = inicio; !m.isAfter(fin); m = m.plusMonths(1)) {
            acc.put(m, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }
        for (Object[] row : transactionRepository.monthlyTotals(userId, desde, hasta)) {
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
            out.add(new MonthlyPoint(m.getYear(), m.getMonthValue(), etiqueta, in, out2, in.subtract(out2),
                    monthlyBudget(budgetRepository.findByUserIdAndPeriodoAnioAndPeriodoMes(userId, m.getYear(), m.getMonthValue()))));
        });
        return out;
    }

    /**
     * Límite de gasto del mes para comparar con ingresos y gastos: el presupuesto global si existe;
     * si no, la suma de los presupuestos por categoría; null si el mes no tiene presupuestos.
     */
    static BigDecimal monthlyBudget(List<Budget> budgets) {
        if (budgets.isEmpty()) return null;
        return budgets.stream()
                .filter(b -> b.getCategory() == null)
                .map(b -> MoneyUtils.scale(b.getLimite()))
                .findFirst()
                .orElseGet(() -> MoneyUtils.scale(budgets.stream()
                        .map(Budget::getLimite)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)));
    }
}
