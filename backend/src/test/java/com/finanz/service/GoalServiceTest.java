package com.finanz.service;

import com.finanz.dto.GoalDtos.ContributionRequest;
import com.finanz.dto.GoalDtos.GoalRequest;
import com.finanz.entity.GoalContribution;
import com.finanz.entity.SavingGoal;
import com.finanz.entity.User;
import com.finanz.entity.enums.GoalStatus;
import com.finanz.exception.BusinessException;
import com.finanz.repository.GoalContributionRepository;
import com.finanz.repository.SavingGoalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GoalServiceTest {

    private final SavingGoalRepository goalRepository = mock(SavingGoalRepository.class);
    private final GoalContributionRepository contributionRepository = mock(GoalContributionRepository.class);
    private final UserService userService = mock(UserService.class);
    private final Clock clock = Clock.fixed(LocalDate.of(2026, 11, 15).atStartOfDay(ZoneId.of("America/Bogota")).toInstant(),
            ZoneId.of("America/Bogota"));
    private GoalService service;
    private SavingGoal goal;

    @BeforeEach
    void setUp() {
        service = new GoalService(goalRepository, contributionRepository, userService, clock);
        User user = new User();
        user.setId(1L);
        goal = new SavingGoal();
        goal.setId(7L);
        goal.setUser(user);
        goal.setNombre("Fondo de emergencia");
        goal.setMontoObjetivo(new BigDecimal("500000"));
        goal.setFechaLimite(LocalDate.of(2026, 12, 15));
        goal.setEstado(GoalStatus.ACTIVA);
    }

    @Test
    void progressIsContributionsOverTarget() {
        when(contributionRepository.sumByGoal(7L)).thenReturn(new BigDecimal("250000"));

        var res = service.toResponse(goal);

        assertThat(res.avance()).isEqualByComparingTo("50");
        assertThat(res.faltante()).isEqualByComparingTo("250000");
        assertThat(res.diasRestantes()).isEqualTo(30);
    }

    @Test
    void displayedProgressNeverExceedsHundredPercent() {
        when(contributionRepository.sumByGoal(7L)).thenReturn(new BigDecimal("650000"));

        var res = service.toResponse(goal);

        assertThat(res.avance()).isEqualByComparingTo("100");
        assertThat(res.faltante()).isEqualByComparingTo("0");
        assertThat(res.acumulado()).isEqualByComparingTo("650000");
    }

    @Test
    void contributionThatReachesTargetCompletesGoal() {
        when(goalRepository.findByIdAndUserIdForUpdate(7L, 1L)).thenReturn(Optional.of(goal));
        when(contributionRepository.save(any(GoalContribution.class))).thenAnswer(inv -> inv.getArgument(0));
        // 400.000 antes del aporte; 500.000 después (justo el objetivo)
        when(contributionRepository.sumByGoal(7L)).thenReturn(new BigDecimal("400000"), new BigDecimal("500000"));

        var res = service.addContribution(1L, 7L, new ContributionRequest(new BigDecimal("100000"), LocalDate.of(2026, 11, 15), null));

        assertThat(res.estado()).isEqualTo(GoalStatus.COMPLETADA);
        assertThat(res.avance()).isEqualByComparingTo("100");
    }

    @Test
    void singleContributionGreaterThanTargetIsRejected() {
        when(goalRepository.findByIdAndUserIdForUpdate(7L, 1L)).thenReturn(Optional.of(goal));
        when(contributionRepository.sumByGoal(7L)).thenReturn(BigDecimal.ZERO);

        assertThatThrownBy(() -> service.addContribution(1L, 7L,
                new ContributionRequest(new BigDecimal("500000.01"), LocalDate.of(2026, 11, 15), null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("500.000")
                .satisfies(e -> assertThat(((BusinessException) e).getCampos()).containsKey("monto"));
        verify(contributionRepository, never()).save(any());
    }

    @Test
    void contributionsCannotAddUpToMoreThanTarget() {
        when(goalRepository.findByIdAndUserIdForUpdate(7L, 1L)).thenReturn(Optional.of(goal));
        when(contributionRepository.sumByGoal(7L)).thenReturn(new BigDecimal("300000"));

        // Faltan 200.000: un aporte de 250.000 haría que la suma (550.000) supere la meta
        assertThatThrownBy(() -> service.addContribution(1L, 7L,
                new ContributionRequest(new BigDecimal("250000"), LocalDate.of(2026, 11, 15), null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("máximo $ 200.000");
        verify(contributionRepository, never()).save(any());
    }

    @Test
    void targetCannotBeLoweredBelowContributions() {
        when(goalRepository.findByIdAndUserIdForUpdate(7L, 1L)).thenReturn(Optional.of(goal));
        when(contributionRepository.sumByGoal(7L)).thenReturn(new BigDecimal("300000"));

        assertThatThrownBy(() -> service.update(1L, 7L,
                new GoalRequest("Fondo de emergencia", new BigDecimal("250000"), LocalDate.of(2026, 12, 15), null)))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCampos()).containsKey("montoObjetivo"));
        assertThat(goal.getMontoObjetivo()).isEqualByComparingTo("500000");
    }

    @Test
    void cannotContributeToCancelledGoal() {
        goal.setEstado(GoalStatus.CANCELADA);
        when(goalRepository.findByIdAndUserIdForUpdate(7L, 1L)).thenReturn(Optional.of(goal));

        assertThatThrownBy(() -> service.addContribution(1L, 7L,
                new ContributionRequest(BigDecimal.TEN, LocalDate.of(2026, 11, 15), null)))
                .isInstanceOf(BusinessException.class);
        verify(contributionRepository, never()).save(any());
    }

    @Test
    void cannotCreateGoalWithPastDeadline() {
        assertThatThrownBy(() -> service.create(1L,
                new GoalRequest("Viaje", new BigDecimal("100"), LocalDate.of(2026, 11, 1), null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("pasado");
    }
}
