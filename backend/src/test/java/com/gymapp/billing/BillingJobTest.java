package com.gymapp.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.User;
import com.gymapp.auth.UserRepository;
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

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.transaction.annotation.Transactional;

/**
 * B19, passo 4: a rotina inteira. Aqui "hoje" é 31/03/2027 em São Paulo, e o YAML diz 10 dias.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class BillingJobTest {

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
    private BillingJob billingJob;

    @Autowired
    private EntityManager entityManager;

    @TestBean
    private Clock clock;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2027-03-31T12:00:00Z"), ZoneId.of("America/Sao_Paulo"));
    }

    private Plan plan;

    @BeforeEach
    void setUp() {
        plan = planRepository.save(Plan.create("Mensal", new Money(9000), 1));
    }

    @Test
    void servidorParadoPorMesesGeraTudoOQueFaltou() {
        enroll("maria", "529.982.247-25", LocalDate.of(2027, 1, 31));

        run();

        // as que já nasceram vencidas ficam atrasadas na mesma rodada
        assertThat(chargeRepository.findAll()).extracting(Charge::getDueDate, Charge::getStatus).containsExactlyInAnyOrder(
                tuple(LocalDate.of(2027, 1, 31), ChargeStatus.OVERDUE),
                tuple(LocalDate.of(2027, 2, 28), ChargeStatus.OVERDUE),
                tuple(LocalDate.of(2027, 3, 31), ChargeStatus.PENDING));
    }

    @Test
    void aMensalidadeNasceDezDiasAntesDeVencer() {
        Membership inTen = enroll("maria", "529.982.247-25", LocalDate.of(2027, 4, 10));
        enroll("joao", "111.444.777-35", LocalDate.of(2027, 4, 11));

        run();

        assertThat(chargeRepository.findAll()).extracting(Charge::getMembershipId).containsExactly(inTen.getId());
    }

    @Test
    void rodarDeNovoNaoMudaNada() {
        enroll("maria", "529.982.247-25", LocalDate.of(2027, 1, 31));

        run();
        run();

        assertThat(chargeRepository.findAll()).extracting(Charge::getStatus).containsExactlyInAnyOrder(
                ChargeStatus.OVERDUE, ChargeStatus.OVERDUE, ChargeStatus.PENDING);
    }

    @Test
    void matriculaCanceladaNaoGeraMais() {
        enroll("maria", "529.982.247-25", LocalDate.of(2027, 1, 31)).cancel(LocalDate.of(2027, 2, 1));

        run();

        assertThat(chargeRepository.count()).isZero();
    }

    // ------------------------------------------------------------------ apoio

    private void run() {
        entityManager.flush();
        billingJob.run();
        entityManager.flush();
        entityManager.clear();
    }

    private Membership enroll(String name, String cpf, LocalDate startsOn) {
        User user = userRepository.save(User.invite(name, new Email(name + "@gymapp.com"), Role.STUDENT));
        Student student = studentRepository.save(Student.register(user.getId(), new Cpf(cpf), null, null, null));
        return membershipRepository.save(Membership.start(student.getId(), plan, startsOn, startsOn));
    }
}
