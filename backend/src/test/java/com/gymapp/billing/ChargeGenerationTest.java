package com.gymapp.billing;

import static org.assertj.core.api.Assertions.assertThat;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.User;
import com.gymapp.auth.UserRepository;
import com.gymapp.memberships.ActiveMembership;
import com.gymapp.memberships.Membership;
import com.gymapp.memberships.MembershipRepository;
import com.gymapp.memberships.Plan;
import com.gymapp.memberships.PlanRepository;
import com.gymapp.people.Student;
import com.gymapp.people.StudentRepository;
import com.gymapp.shared.domain.Cpf;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.domain.Money;

import jakarta.persistence.EntityManager;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

/**
 * B19, passos 2 e 3: criar as mensalidades que faltam e marcar as atrasadas.
 *
 * Os dois são idempotentes: rodar de novo não muda nada.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class ChargeGenerationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private PlanRepository planRepository;

    @Autowired
    private MembershipRepository membershipRepository;

    @Autowired
    private ChargeRepository chargeRepository;

    @Autowired
    private ChargeService chargeService;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final LocalDate START = LocalDate.of(2027, 1, 9);

    private Membership membership;
    private ActiveMembership active;

    @BeforeEach
    void setUp() {
        User maria = userRepository.save(User.invite("Maria", new Email("maria@gymapp.com"), Role.STUDENT));
        Student student = studentRepository.save(Student.register(maria.getId(), new Cpf("529.982.247-25"), null, null, null));
        Plan plan = planRepository.save(Plan.create("Mensal", new Money(9000), 1));
        membership = membershipRepository.save(Membership.start(student.getId(), plan, START, START));
        active = new ActiveMembership(membership.getId(), membership.getPrice(), membership.getPeriodMonths(), START);
        entityManager.flush();
    }

    // --------------------------------------------------------- passo 2: gerar as que faltam

    @Test
    void criaSoAsQueFaltam() {
        charge(START);

        chargeService.generateUntil(active, LocalDate.of(2027, 3, 9));

        assertThat(chargeRepository.findAll()).extracting(Charge::getDueDate)
                .containsExactlyInAnyOrder(START, LocalDate.of(2027, 2, 9), LocalDate.of(2027, 3, 9));
        assertThat(chargeRepository.findAll()).allSatisfy(charge -> {
            assertThat(charge.getStatus()).isEqualTo(ChargeStatus.PENDING);
            assertThat(charge.getAmount()).isEqualTo(new Money(9000));
        });
    }

    @Test
    void gerarDeNovoNaoDuplica() {
        chargeService.generateUntil(active, LocalDate.of(2027, 3, 9));
        chargeService.generateUntil(active, LocalDate.of(2027, 3, 9));

        refresh();
        assertThat(chargeRepository.count()).isEqualTo(3);
    }

    @Test
    void aCanceladaPelaRecepcaoNaoRenasce() {
        Charge cancelled = charge(START);
        cancelled.cancel();

        chargeService.generateUntil(active, START);

        assertThat(chargeRepository.count()).isEqualTo(1);
    }

    // ------------------------------------------------------------- passo 3: marcar atrasadas

    @Test
    void marcaSoAsPendentesQueJaVenceram() {
        Charge yesterday = charge(START.minusDays(1));
        Charge today = charge(START);
        Charge tomorrow = charge(START.plusDays(1));

        assertThat(chargeService.markOverdue(START)).isEqualTo(1);

        assertThat(statusOf(yesterday)).isEqualTo(ChargeStatus.OVERDUE);
        assertThat(statusOf(today)).isEqualTo(ChargeStatus.PENDING);
        assertThat(statusOf(tomorrow)).isEqualTo(ChargeStatus.PENDING);
    }

    @Test
    void naoMexeNaPagaNemNaCancelada() {
        Charge paid = charge(START.minusDays(2));
        paid.pay(PaymentMethod.PIX, null, START);
        Charge cancelled = charge(START.minusDays(1));
        cancelled.cancel();

        assertThat(chargeService.markOverdue(START)).isZero();

        assertThat(statusOf(paid)).isEqualTo(ChargeStatus.PAID);
        assertThat(statusOf(cancelled)).isEqualTo(ChargeStatus.CANCELLED);
    }

    @Test
    void marcarTambemSomaAVersao() {
        // um UPDATE em massa não passa pelo @Version: sem somar a versão, uma baixa que leu a linha
        // antes gravaria por cima sem perceber a mudança (B18, passo 4)
        Charge yesterday = charge(START.minusDays(1));
        entityManager.flush();
        Long before = (Long) ReflectionTestUtils.getField(yesterday, "version");

        chargeService.markOverdue(START);

        Long after = jdbcTemplate.queryForObject("select version from charges where id = ?", Long.class, yesterday.getId());
        assertThat(after).isEqualTo(before + 1);
    }

    // ------------------------------------------------------------------ apoio

    private Charge charge(LocalDate dueDate) {
        return chargeRepository.save(Charge.issue(membership.getId(), new Money(9000), dueDate));
    }

    private ChargeStatus statusOf(Charge charge) {
        refresh();
        return chargeRepository.findById(charge.getId()).orElseThrow().getStatus();
    }

    /** grava o que está pendente e esquece o cache do JPA: a leitura vem do banco */
    private void refresh() {
        entityManager.flush();
        entityManager.clear();
    }
}
