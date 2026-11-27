package com.finanz.controller;

import com.finanz.dto.BudgetDtos.BudgetRequest;
import com.finanz.dto.BudgetDtos.BudgetResponse;
import com.finanz.dto.StatsDtos.AlertResponse;
import com.finanz.security.SecurityUtils;
import com.finanz.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api")
public class BudgetController {

    private final BudgetService budgetService;
    private final Clock clock;

    public BudgetController(BudgetService budgetService, Clock clock) {
        this.budgetService = budgetService;
        this.clock = clock;
    }

    @GetMapping("/budgets")
    public List<BudgetResponse> list(@RequestParam(required = false) Integer mes,
                                     @RequestParam(required = false) Integer anio) {
        YearMonth ym = resolve(mes, anio);
        return budgetService.list(SecurityUtils.currentUserId(), ym.getMonthValue(), ym.getYear());
    }

    @PostMapping("/budgets")
    @ResponseStatus(HttpStatus.CREATED)
    public BudgetResponse create(@Valid @RequestBody BudgetRequest req) {
        return budgetService.create(SecurityUtils.currentUserId(), req);
    }

    @PutMapping("/budgets/{id}")
    public BudgetResponse update(@PathVariable Long id, @Valid @RequestBody BudgetRequest req) {
        return budgetService.update(SecurityUtils.currentUserId(), id, req);
    }

    @DeleteMapping("/budgets/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        budgetService.delete(SecurityUtils.currentUserId(), id);
    }

    @GetMapping("/alerts")
    public List<AlertResponse> alerts(@RequestParam(required = false) Integer mes,
                                      @RequestParam(required = false) Integer anio) {
        YearMonth ym = resolve(mes, anio);
        return budgetService.alerts(SecurityUtils.currentUserId(), ym.getMonthValue(), ym.getYear());
    }

    private YearMonth resolve(Integer mes, Integer anio) {
        YearMonth now = YearMonth.now(clock);
        int m = mes == null ? now.getMonthValue() : mes;
        int a = anio == null ? now.getYear() : anio;
        if (m < 1 || m > 12) throw new com.finanz.exception.BusinessException("El mes debe estar entre 1 y 12");
        return YearMonth.of(a, m);
    }
}
