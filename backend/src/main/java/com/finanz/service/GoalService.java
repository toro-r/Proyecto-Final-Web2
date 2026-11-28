package com.finanz.service;

import com.finanz.dto.GoalDtos.*;
import com.finanz.entity.GoalContribution;
import com.finanz.entity.SavingGoal;
import com.finanz.entity.enums.GoalStatus;
import com.finanz.exception.BusinessException;
import com.finanz.exception.ResourceNotFoundException;
import com.finanz.repository.GoalContributionRepository;
import com.finanz.repository.SavingGoalRepository;
import com.finanz.util.MoneyUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class GoalService {

    private final SavingGoalRepository goalRepository;
    private final GoalContributionRepository contributionRepository;
    private final UserService userService;
    private final Clock clock;

    public GoalService(SavingGoalRepository goalRepository, GoalContributionRepository contributionRepository,
                       UserService userService, Clock clock) {
        this.goalRepository = goalRepository;
        this.contributionRepository = contributionRepository;
        this.userService = userService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<GoalResponse> list(Long userId) {
        return goalRepository.findByUserIdOrderByFechaLimiteAsc(userId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public GoalResponse get(Long userId, Long id) {
        return toResponse(getOwned(userId, id));
    }

    @Transactional
    public GoalResponse create(Long userId, GoalRequest req) {
        if (req.fechaLimite().isBefore(LocalDate.now(clock))) {
            throw new BusinessException("La fecha límite no puede estar en el pasado");
        }
        SavingGoal g = new SavingGoal();
        g.setUser(userService.getEntity(userId));
        g.setNombre(req.nombre().trim());
        g.setMontoObjetivo(MoneyUtils.scale(req.montoObjetivo()));
        g.setFechaLimite(req.fechaLimite());
        g.setEstado(GoalStatus.ACTIVA);
        return toResponse(goalRepository.save(g));
    }

    @Transactional
    public GoalResponse update(Long userId, Long id, GoalRequest req) {
        SavingGoal g = getOwnedForUpdate(userId, id);
        BigDecimal nuevoObjetivo = MoneyUtils.scale(req.montoObjetivo());
        BigDecimal acumulado = MoneyUtils.scale(contributionRepository.sumByGoal(g.getId()));
        // Regla: los aportes nunca pueden superar la meta, tampoco bajando el objetivo después de aportar.
        if (nuevoObjetivo.compareTo(acumulado) < 0) {
            throw new BusinessException("El monto objetivo no puede ser menor que lo ya aportado ($ "
                    + MoneyUtils.format(acumulado) + ").", "montoObjetivo");
        }
        g.setNombre(req.nombre().trim());
        g.setMontoObjetivo(nuevoObjetivo);
        g.setFechaLimite(req.fechaLimite());
        if (req.estado() == GoalStatus.CANCELADA) {
            g.setEstado(GoalStatus.CANCELADA);
        } else {
            // ACTIVA/COMPLETADA se recalculan según los aportes (no se puede marcar completada "a mano").
            refreshStatus(g, contributionRepository.sumByGoal(g.getId()));
        }
        return toResponse(g);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        goalRepository.delete(getOwned(userId, id));
    }

    @Transactional(readOnly = true)
    public List<ContributionResponse> listContributions(Long userId, Long goalId) {
        getOwned(userId, goalId);
        return contributionRepository.findByGoalIdOrderByFechaDescIdDesc(goalId).stream()
                .map(ContributionResponse::from).toList();
    }

    @Transactional
    public GoalResponse addContribution(Long userId, Long goalId, ContributionRequest req) {
        // Bloquea la meta: la suma de aportes se valida sin que otro aporte simultáneo se cuele.
        SavingGoal g = getOwnedForUpdate(userId, goalId);
        if (g.getEstado() == GoalStatus.CANCELADA) {
            throw new BusinessException("No puedes aportar a una meta cancelada");
        }
        if (g.getEstado() == GoalStatus.COMPLETADA) {
            throw new BusinessException("Esta meta ya está completada");
        }
        BigDecimal monto = MoneyUtils.scale(req.monto());
        if (monto.signum() <= 0) {
            throw new BusinessException("El monto debe ser mayor que cero", "monto");
        }
        // Regla: la suma de todos los aportes (los anteriores + este) nunca puede superar el monto de la meta.
        BigDecimal faltante = MoneyUtils.scale(g.getMontoObjetivo())
                .subtract(MoneyUtils.scale(contributionRepository.sumByGoal(g.getId())));
        if (monto.compareTo(faltante) > 0) {
            throw new BusinessException("El aporte supera el valor de la meta. Puedes aportar máximo $ "
                    + MoneyUtils.format(faltante) + ".", "monto");
        }
        GoalContribution c = new GoalContribution();
        c.setGoal(g);
        c.setMonto(monto);
        c.setFecha(req.fecha());
        c.setNota(req.nota() == null ? null : req.nota().trim());
        contributionRepository.save(c);
        refreshStatus(g, contributionRepository.sumByGoal(g.getId()));
        return toResponse(g);
    }

    @Transactional
    public GoalResponse deleteContribution(Long userId, Long goalId, Long contributionId) {
        SavingGoal g = getOwned(userId, goalId);
        GoalContribution c = contributionRepository.findByIdAndGoalId(contributionId, goalId)
                .orElseThrow(() -> new ResourceNotFoundException("Aporte no encontrado"));
        g.getAportes().remove(c);
        contributionRepository.delete(c);
        contributionRepository.flush();
        if (g.getEstado() != GoalStatus.CANCELADA) {
            refreshStatus(g, contributionRepository.sumByGoal(g.getId()));
        }
        return toResponse(g);
    }

    /** Avance = total aportes / monto objetivo, mostrado con tope de 100%. */
    GoalResponse toResponse(SavingGoal g) {
        BigDecimal acumulado = MoneyUtils.scale(contributionRepository.sumByGoal(g.getId()));
        BigDecimal objetivo = MoneyUtils.scale(g.getMontoObjetivo());
        BigDecimal faltante = objetivo.subtract(acumulado).max(BigDecimal.ZERO).setScale(2);
        BigDecimal avance = MoneyUtils.cappedPercentage(acumulado, objetivo);
        long dias = Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(clock), g.getFechaLimite()));
        return new GoalResponse(g.getId(), g.getNombre(), objetivo, g.getFechaLimite(), g.getEstado(),
                acumulado, faltante, avance, dias);
    }

    private static void refreshStatus(SavingGoal g, BigDecimal acumulado) {
        g.setEstado(MoneyUtils.nz(acumulado).compareTo(g.getMontoObjetivo()) >= 0
                ? GoalStatus.COMPLETADA : GoalStatus.ACTIVA);
    }

    private SavingGoal getOwnedForUpdate(Long userId, Long id) {
        return goalRepository.findByIdAndUserIdForUpdate(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Meta no encontrada"));
    }

    private SavingGoal getOwned(Long userId, Long id) {
        return goalRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Meta no encontrada"));
    }
}
