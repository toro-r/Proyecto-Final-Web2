package com.finanz.config;

import com.finanz.entity.*;
import com.finanz.entity.enums.ChallengeType;
import com.finanz.entity.enums.GoalStatus;
import com.finanz.entity.enums.Role;
import com.finanz.entity.enums.TransactionType;
import com.finanz.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.finanz.entity.enums.TransactionType.GASTO;
import static com.finanz.entity.enums.TransactionType.INGRESO;

/**
 * Carga inicial idempotente: categorías base, retos, usuario administrador y (opcional) un usuario demo
 * con datos ficticios para la sustentación.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private final SavingGoalRepository goalRepository;
    private final GoalContributionRepository contributionRepository;
    private final ChallengeRepository challengeRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Value("${app.seed.admin-email}") private String adminEmail;
    @Value("${app.seed.admin-password}") private String adminPassword;
    @Value("${app.seed.demo-data:true}") private boolean demoData;
    @Value("${app.seed.demo-email}") private String demoEmail;
    @Value("${app.seed.demo-password}") private String demoPassword;

    public DataSeeder(CategoryRepository categoryRepository, UserRepository userRepository,
                      TransactionRepository transactionRepository, BudgetRepository budgetRepository,
                      SavingGoalRepository goalRepository, GoalContributionRepository contributionRepository,
                      ChallengeRepository challengeRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.budgetRepository = budgetRepository;
        this.goalRepository = goalRepository;
        this.contributionRepository = contributionRepository;
        this.challengeRepository = challengeRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedCategories();
        seedChallenges();
        seedUser(adminEmail, adminPassword, "Administrador FinanZ", Role.ADMIN);
        if (demoData && !userRepository.existsByEmailIgnoreCase(demoEmail)) {
            User demo = seedUser(demoEmail, demoPassword, "Alex Demo", Role.USER);
            seedDemoData(demo);
            log.info("Usuario demo creado: {}", demoEmail);
        }
    }

    private void seedCategories() {
        if (categoryRepository.countByEsDefaultTrue() > 0) return;
        categoryRepository.saveAll(List.of(
                new Category("Alimentación", GASTO, true, "#F97316"),
                new Category("Transporte", GASTO, true, "#3B82F6"),
                new Category("Estudio", GASTO, true, "#8B5CF6"),
                new Category("Ocio", GASTO, true, "#EC4899"),
                new Category("Vivienda", GASTO, true, "#14B8A6"),
                new Category("Salud", GASTO, true, "#EF4444"),
                new Category("Otros", GASTO, true, "#6B7280"),
                new Category("Salario", INGRESO, true, "#16A34A"),
                new Category("Mesada", INGRESO, true, "#22C55E"),
                new Category("Freelance", INGRESO, true, "#0EA5E9"),
                new Category("Otros ingresos", INGRESO, true, "#84CC16")
        ));
        log.info("Categorías base creadas");
    }

    private void seedChallenges() {
        if (challengeRepository.count() > 0) return;
        Map<String, Category> cats = defaultsByName();
        challengeRepository.save(challenge("Semana sin domicilios",
                "Gasta máximo $60.000 en Alimentación durante 7 días.",
                ChallengeType.LIMITAR_GASTO_CATEGORIA, "60000", 7, cats.get("Alimentación")));
        challengeRepository.save(challenge("Ahorra $200.000 este mes",
                "Logra que tus ingresos superen tus gastos en $200.000 durante 30 días.",
                ChallengeType.AHORRAR_MONTO, "200000", 30, null));
        challengeRepository.save(challenge("Ocio consciente",
                "No gastes más de $50.000 en Ocio durante 15 días.",
                ChallengeType.LIMITAR_GASTO_CATEGORIA, "50000", 15, cats.get("Ocio")));
    }

    private User seedUser(String email, String password, String nombre, Role role) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email.toLowerCase());
            u.setNombre(nombre);
            u.setPasswordHash(passwordEncoder.encode(password));
            u.setRole(role);
            return userRepository.save(u);
        });
    }

    private void seedDemoData(User demo) {
        Map<String, Category> c = defaultsByName();
        LocalDate hoy = LocalDate.now(clock);
        YearMonth actual = YearMonth.from(hoy);

        // Dos meses anteriores completos + mes actual hasta hoy.
        for (int i = 2; i >= 0; i--) {
            YearMonth m = actual.minusMonths(i);
            tx(demo, INGRESO, "2300000", day(m, 1, hoy), c.get("Salario"), "Pago quincena/mes");
            tx(demo, INGRESO, "200000", day(m, 15, hoy), c.get("Freelance"), "Prueba de software freelance");
            tx(demo, GASTO, "120000", day(m, 3, hoy), c.get("Alimentación"), "Mercado semanal");
            tx(demo, GASTO, "85000", day(m, 12, hoy), c.get("Alimentación"), "Almuerzos universidad");
            tx(demo, GASTO, "55000", day(m, 20, hoy), c.get("Alimentación"), "Domicilios");
            tx(demo, GASTO, "72000", day(m, 5, hoy), c.get("Transporte"), "Gasolina moto");
            tx(demo, GASTO, "200000", day(m, 7, hoy), c.get("Estudio"), "Curso en línea y libros");
            tx(demo, GASTO, i == 0 ? "60000" : "45000", day(m, 18, hoy), c.get("Ocio"), "Cine y salida");
            tx(demo, GASTO, "350000", day(m, 2, hoy), c.get("Vivienda"), "Aporte a la casa");
            tx(demo, GASTO, "40000", day(m, 22, hoy), c.get("Otros"), "Suscripciones");
        }

        budget(demo, actual, null, "1200000");
        budget(demo, actual, c.get("Alimentación"), "400000");
        budget(demo, actual, c.get("Transporte"), "180000");
        budget(demo, actual, c.get("Estudio"), "250000");
        budget(demo, actual, c.get("Ocio"), "100000");

        SavingGoal fondo = goal(demo, "Fondo de emergencia", "500000", hoy.plusMonths(3));
        contribution(fondo, "150000", hoy.minusMonths(1), "Primer aporte");
        contribution(fondo, "100000", hoy, "Aporte del mes");

        SavingGoal portatil = goal(demo, "Portátil nuevo", "3000000", hoy.plusMonths(8));
        contribution(portatil, "600000", hoy.minusMonths(2), "Ahorro inicial");
    }

    // ---------- helpers ----------

    private Map<String, Category> defaultsByName() {
        return categoryRepository.findByEsDefaultTrueOrderByTipoAscNombreAsc().stream()
                .collect(Collectors.toMap(Category::getNombre, Function.identity()));
    }

    private static LocalDate day(YearMonth m, int d, LocalDate hoy) {
        LocalDate date = m.atDay(Math.min(d, m.lengthOfMonth()));
        return date.isAfter(hoy) ? hoy : date;
    }

    private void tx(User u, TransactionType tipo, String monto, LocalDate fecha, Category cat, String desc) {
        Transaction t = new Transaction();
        t.setUser(u);
        t.setTipo(tipo);
        t.setMonto(new BigDecimal(monto));
        t.setFecha(fecha);
        t.setCategory(cat);
        t.setDescripcion(desc);
        transactionRepository.save(t);
    }

    private void budget(User u, YearMonth m, Category cat, String limite) {
        Budget b = new Budget();
        b.setUser(u);
        b.setPeriodoMes(m.getMonthValue());
        b.setPeriodoAnio(m.getYear());
        b.setCategory(cat);
        b.setLimite(new BigDecimal(limite));
        budgetRepository.save(b);
    }

    private SavingGoal goal(User u, String nombre, String objetivo, LocalDate limite) {
        SavingGoal g = new SavingGoal();
        g.setUser(u);
        g.setNombre(nombre);
        g.setMontoObjetivo(new BigDecimal(objetivo));
        g.setFechaLimite(limite);
        g.setEstado(GoalStatus.ACTIVA);
        return goalRepository.save(g);
    }

    private void contribution(SavingGoal g, String monto, LocalDate fecha, String nota) {
        GoalContribution c = new GoalContribution();
        c.setGoal(g);
        c.setMonto(new BigDecimal(monto));
        c.setFecha(fecha);
        c.setNota(nota);
        contributionRepository.save(c);
    }

    private static Challenge challenge(String nombre, String desc, ChallengeType tipo, String monto, int dias, Category cat) {
        Challenge ch = new Challenge();
        ch.setNombre(nombre);
        ch.setDescripcion(desc);
        ch.setTipo(tipo);
        ch.setMontoObjetivo(new BigDecimal(monto));
        ch.setDuracionDias(dias);
        ch.setCategory(cat);
        return ch;
    }
}
