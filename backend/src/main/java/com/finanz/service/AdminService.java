package com.finanz.service;

import com.finanz.dto.AdminDtos.MetricsResponse;
import com.finanz.dto.AdminDtos.MonthCount;
import com.finanz.entity.enums.GoalStatus;
import com.finanz.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Métricas generales para el administrador. Por privacidad solo expone conteos agregados:
 * nunca montos, descripciones ni datos de un usuario en particular.
 */
@Service
public class AdminService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final SavingGoalRepository goalRepository;
    private final CategoryRepository categoryRepository;
    private final ChallengeRepository challengeRepository;
    private final Clock clock;

    public AdminService(UserRepository userRepository, TransactionRepository transactionRepository,
                        SavingGoalRepository goalRepository, CategoryRepository categoryRepository,
                        ChallengeRepository challengeRepository, Clock clock) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.goalRepository = goalRepository;
        this.categoryRepository = categoryRepository;
        this.challengeRepository = challengeRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public MetricsResponse metrics() {
        YearMonth ym = YearMonth.now(clock);
        List<MonthCount> porMes = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth m = ym.minusMonths(i);
            String etiqueta = m.getMonth().getDisplayName(TextStyle.SHORT, Locale.of("es", "CO")).replace(".", "")
                    + " " + m.getYear();
            porMes.add(new MonthCount(etiqueta, transactionRepository.countBetween(m.atDay(1), m.atEndOfMonth())));
        }
        return new MetricsResponse(
                userRepository.count(),
                userRepository.countByCreadoEnAfter(ym.atDay(1).atStartOfDay()),
                transactionRepository.countActiveUsersBetween(ym.atDay(1), ym.atEndOfMonth()),
                transactionRepository.count(),
                transactionRepository.countBetween(ym.atDay(1), ym.atEndOfMonth()),
                goalRepository.count(),
                goalRepository.countByEstado(GoalStatus.COMPLETADA),
                categoryRepository.countByEsDefaultTrue(),
                challengeRepository.findByActivoTrueOrderByIdAsc().size(),
                porMes);
    }
}
