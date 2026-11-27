package com.finanz.service;

import com.finanz.dto.BudgetDtos.AlertLevel;
import com.finanz.dto.BudgetDtos.BudgetRequest;
import com.finanz.dto.BudgetDtos.BudgetResponse;
import com.finanz.dto.StatsDtos.AlertResponse;
import com.finanz.entity.Budget;
import com.finanz.entity.Category;
import com.finanz.entity.User;
import com.finanz.entity.enums.TransactionType;
import com.finanz.exception.BusinessException;
import com.finanz.exception.ResourceNotFoundException;
import com.finanz.repository.BudgetRepository;
import com.finanz.repository.TransactionRepository;
import com.finanz.util.MoneyUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final TransactionRepository transactionRepository;
    private final CategoryService categoryService;
    private final UserService userService;

    public BudgetService(BudgetRepository budgetRepository, TransactionRepository transactionRepository,
                         CategoryService categoryService, UserService userService) {
        this.budgetRepository = budgetRepository;
        this.transactionRepository = transactionRepository;
        this.categoryService = categoryService;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<BudgetResponse> list(Long userId, int mes, int anio) {
        User user = userService.getEntity(userId);
        return budgetRepository.findByUserIdAndPeriodoAnioAndPeriodoMes(userId, anio, mes).stream()
                .map(b -> toResponse(b, user.getUmbralAlerta()))
                // Global primero, luego por nombre de categoría
                .sorted(Comparator.comparing(BudgetResponse::global).reversed()
                        .thenComparing(r -> Objects.toString(r.categoryNombre(), "")))
                .toList();
    }

    @Transactional
    public BudgetResponse create(Long userId, BudgetRequest req) {
        User user = userService.getEntity(userId);
        Category category = resolveCategory(userId, req.categoryId());
        ensureNotDuplicated(userId, req, category, null);
        Budget b = new Budget();
        b.setUser(user);
        apply(b, req, category);
        return toResponse(budgetRepository.save(b), user.getUmbralAlerta());
    }

    @Transactional
    public BudgetResponse update(Long userId, Long id, BudgetRequest req) {
        Budget b = getOwned(userId, id);
        Category category = resolveCategory(userId, req.categoryId());
        ensureNotDuplicated(userId, req, category, b);
        apply(b, req, category);
        return toResponse(b, b.getUser().getUmbralAlerta());
    }

    @Transactional
    public void delete(Long userId, Long id) {
        budgetRepository.delete(getOwned(userId, id));
    }

    /** RF-09: presupuestos del periodo cuyo consumo alcanzó el umbral configurado por el usuario. */
    @Transactional(readOnly = true)
    public List<AlertResponse> alerts(Long userId, int mes, int anio) {
        User user = userService.getEntity(userId);
        return list(userId, mes, anio).stream()
                .filter(r -> r.estadoAlerta() != AlertLevel.OK)
                .map(r -> new AlertResponse(r.estadoAlerta(), alertMessage(r, user.getUmbralAlerta()), r.id(), r.porcentaje()))
                .toList();
    }

    /** Calcula el consumo del presupuesto: el gasto del mismo periodo (y categoría, si aplica) frente al límite. */
    BudgetResponse toResponse(Budget b, int umbral) {
        YearMonth ym = YearMonth.of(b.getPeriodoAnio(), b.getPeriodoMes());
        LocalDate desde = ym.atDay(1);
        LocalDate hasta = ym.atEndOfMonth();
        Long userId = b.getUser().getId();
        boolean global = b.getCategory() == null;

        BigDecimal gastado = global
                ? transactionRepository.sumByType(userId, TransactionType.GASTO, desde, hasta)
                : transactionRepository.sumExpensesByCategory(userId, b.getCategory().getId(), desde, hasta);
        gastado = MoneyUtils.scale(gastado);

        BigDecimal limite = MoneyUtils.scale(b.getLimite());
        BigDecimal porcentaje = MoneyUtils.percentage(gastado, limite);
        AlertLevel nivel = alertLevel(porcentaje, umbral);

        return new BudgetResponse(b.getId(), b.getPeriodoMes(), b.getPeriodoAnio(), limite,
                global ? null : b.getCategory().getId(),
                global ? null : b.getCategory().getNombre(),
                global ? null : b.getCategory().getColor(),
                global, gastado, limite.subtract(gastado), porcentaje, nivel);
    }

    static AlertLevel alertLevel(BigDecimal porcentaje, int umbral) {
        if (porcentaje.compareTo(MoneyUtils.HUNDRED) >= 0) return AlertLevel.EXCEDIDO;
        if (porcentaje.compareTo(BigDecimal.valueOf(umbral)) >= 0) return AlertLevel.ADVERTENCIA;
        return AlertLevel.OK;
    }

    private static String alertMessage(BudgetResponse r, int umbral) {
        String nombre = r.global() ? "tu presupuesto global del mes" : "tu presupuesto de " + r.categoryNombre();
        String pct = r.porcentaje().stripTrailingZeros().toPlainString();
        if (r.estadoAlerta() == AlertLevel.EXCEDIDO) {
            return "Superaste " + nombre + " (" + pct + "% usado).";
        }
        return "Has usado el " + pct + "% de " + nombre + " (umbral " + umbral + "%).";
    }

    private Category resolveCategory(Long userId, Long categoryId) {
        if (categoryId == null) return null;
        Category c = categoryService.getUsable(userId, categoryId);
        if (c.getTipo() != TransactionType.GASTO) {
            throw new BusinessException("Solo se pueden presupuestar categorías de gasto");
        }
        return c;
    }

    private void ensureNotDuplicated(Long userId, BudgetRequest req, Category category, Budget current) {
        boolean samePeriodAndCategory = current != null
                && current.getPeriodoAnio().equals(req.periodoAnio())
                && current.getPeriodoMes().equals(req.periodoMes())
                && Objects.equals(current.getCategory() == null ? null : current.getCategory().getId(),
                category == null ? null : category.getId());
        if (samePeriodAndCategory) return;

        boolean exists = category == null
                ? budgetRepository.existsByUserIdAndPeriodoAnioAndPeriodoMesAndCategoryIsNull(userId, req.periodoAnio(), req.periodoMes())
                : budgetRepository.existsByUserIdAndPeriodoAnioAndPeriodoMesAndCategoryId(userId, req.periodoAnio(), req.periodoMes(), category.getId());
        if (exists) {
            throw new BusinessException(category == null
                    ? "Ya existe un presupuesto global para ese mes"
                    : "Ya existe un presupuesto para " + category.getNombre() + " en ese mes", HttpStatus.CONFLICT);
        }
    }

    private void apply(Budget b, BudgetRequest req, Category category) {
        b.setPeriodoMes(req.periodoMes());
        b.setPeriodoAnio(req.periodoAnio());
        b.setLimite(MoneyUtils.scale(req.limite()));
        b.setCategory(category);
    }

    private Budget getOwned(Long userId, Long id) {
        return budgetRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Presupuesto no encontrado"));
    }
}
