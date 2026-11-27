package com.finanz.service;

import com.finanz.dto.ChallengeDtos.*;
import com.finanz.entity.Category;
import com.finanz.entity.Challenge;
import com.finanz.entity.ChallengeParticipation;
import com.finanz.entity.enums.ChallengeType;
import com.finanz.entity.enums.TransactionType;
import com.finanz.exception.BusinessException;
import com.finanz.exception.ResourceNotFoundException;
import com.finanz.repository.CategoryRepository;
import com.finanz.repository.ChallengeParticipationRepository;
import com.finanz.repository.ChallengeRepository;
import com.finanz.repository.TransactionRepository;
import com.finanz.util.MoneyUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** RF-10 (opcional): retos de ahorro con seguimiento automático a partir de los movimientos. */
@Service
public class ChallengeService {

    private final ChallengeRepository challengeRepository;
    private final ChallengeParticipationRepository participationRepository;
    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final UserService userService;
    private final Clock clock;

    public ChallengeService(ChallengeRepository challengeRepository,
                            ChallengeParticipationRepository participationRepository,
                            TransactionRepository transactionRepository, CategoryRepository categoryRepository,
                            UserService userService, Clock clock) {
        this.challengeRepository = challengeRepository;
        this.participationRepository = participationRepository;
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.userService = userService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ChallengeResponse> available(Long userId) {
        LocalDate hoy = LocalDate.now(clock);
        return challengeRepository.findByActivoTrueOrderByIdAsc().stream()
                .map(c -> ChallengeResponse.from(c,
                        participationRepository.existsByUserIdAndChallengeIdAndFechaFinGreaterThanEqual(userId, c.getId(), hoy)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ParticipationResponse> mine(Long userId) {
        return participationRepository.findByUserIdOrderByFechaInicioDesc(userId).stream()
                .map(this::progress).toList();
    }

    @Transactional
    public ParticipationResponse join(Long userId, Long challengeId) {
        Challenge c = challengeRepository.findById(challengeId).filter(Challenge::isActivo)
                .orElseThrow(() -> new ResourceNotFoundException("Reto no encontrado"));
        LocalDate hoy = LocalDate.now(clock);
        if (participationRepository.existsByUserIdAndChallengeIdAndFechaFinGreaterThanEqual(userId, challengeId, hoy)) {
            throw new BusinessException("Ya estás participando en este reto", HttpStatus.CONFLICT);
        }
        ChallengeParticipation p = new ChallengeParticipation();
        p.setUser(userService.getEntity(userId));
        p.setChallenge(c);
        p.setFechaInicio(hoy);
        p.setFechaFin(hoy.plusDays(c.getDuracionDias() - 1L));
        return progress(participationRepository.save(p));
    }

    @Transactional
    public void leave(Long userId, Long participationId) {
        participationRepository.delete(participationRepository.findByIdAndUserId(participationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Participación no encontrada")));
    }

    // ---------- Administración ----------

    @Transactional(readOnly = true)
    public List<ChallengeResponse> listAll() {
        return challengeRepository.findAll().stream().map(c -> ChallengeResponse.from(c, false)).toList();
    }

    @Transactional
    public ChallengeResponse create(ChallengeRequest req) {
        Challenge c = new Challenge();
        c.setNombre(req.nombre().trim());
        c.setDescripcion(req.descripcion());
        c.setTipo(req.tipo());
        c.setMontoObjetivo(MoneyUtils.scale(req.montoObjetivo()));
        c.setDuracionDias(req.duracionDias());
        if (req.tipo() == ChallengeType.LIMITAR_GASTO_CATEGORIA) {
            if (req.categoryId() == null) {
                throw new BusinessException("Este tipo de reto requiere una categoría de gasto");
            }
            Category cat = categoryRepository.findById(req.categoryId()).filter(Category::isEsDefault)
                    .orElseThrow(() -> new ResourceNotFoundException("Categoría base no encontrada"));
            if (cat.getTipo() != TransactionType.GASTO) {
                throw new BusinessException("La categoría del reto debe ser de gasto");
            }
            c.setCategory(cat);
        }
        return ChallengeResponse.from(challengeRepository.save(c), false);
    }

    @Transactional
    public void deactivate(Long id) {
        Challenge c = challengeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reto no encontrado"));
        c.setActivo(false);
    }

    // ---------- Cálculo de progreso ----------

    ParticipationResponse progress(ChallengeParticipation p) {
        Challenge c = p.getChallenge();
        Long userId = p.getUser().getId();
        LocalDate hoy = LocalDate.now(clock);
        LocalDate corte = hoy.isBefore(p.getFechaFin()) ? hoy : p.getFechaFin();
        boolean terminado = hoy.isAfter(p.getFechaFin());
        BigDecimal objetivo = MoneyUtils.scale(c.getMontoObjetivo());

        BigDecimal valor;
        BigDecimal porcentaje;
        ChallengeState estado;
        String mensaje;

        if (c.getTipo() == ChallengeType.AHORRAR_MONTO) {
            BigDecimal ing = transactionRepository.sumByType(userId, TransactionType.INGRESO, p.getFechaInicio(), corte);
            BigDecimal gas = transactionRepository.sumByType(userId, TransactionType.GASTO, p.getFechaInicio(), corte);
            valor = MoneyUtils.scale(ing.subtract(gas));
            porcentaje = valor.signum() <= 0 ? MoneyUtils.scale(BigDecimal.ZERO) : MoneyUtils.cappedPercentage(valor, objetivo);
            if (valor.compareTo(objetivo) >= 0) {
                estado = ChallengeState.CUMPLIDO;
                mensaje = "¡Lo lograste! Ahorraste la meta del reto.";
            } else if (terminado) {
                estado = ChallengeState.FALLIDO;
                mensaje = "El reto terminó sin alcanzar el ahorro objetivo.";
            } else {
                estado = ChallengeState.EN_CURSO;
                mensaje = "Llevas ahorrado el " + porcentaje.stripTrailingZeros().toPlainString() + "% del objetivo.";
            }
        } else {
            valor = MoneyUtils.scale(transactionRepository.sumExpensesByCategory(userId, c.getCategory().getId(),
                    p.getFechaInicio(), corte));
            porcentaje = MoneyUtils.percentage(valor, objetivo);
            if (valor.compareTo(objetivo) > 0) {
                estado = ChallengeState.FALLIDO;
                mensaje = "Superaste el límite de gasto del reto.";
            } else if (terminado) {
                estado = ChallengeState.CUMPLIDO;
                mensaje = "¡Reto cumplido! Te mantuviste dentro del límite.";
            } else {
                estado = ChallengeState.EN_CURSO;
                mensaje = "Has usado el " + porcentaje.stripTrailingZeros().toPlainString() + "% del límite.";
            }
        }
        return new ParticipationResponse(p.getId(), ChallengeResponse.from(c, !terminado), p.getFechaInicio(),
                p.getFechaFin(), valor, objetivo, porcentaje, estado, mensaje);
    }
}
