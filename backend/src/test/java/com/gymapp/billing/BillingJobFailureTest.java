package com.gymapp.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;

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

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * B19, passo 4: uma matrícula com problema não pode deixar as outras sem cobrança.
 *
 * A gravação da segunda mensalidade da Maria falha de propósito. Ela fica sem nenhuma (tudo ou nada
 * por matrícula), e a do João é gerada normalmente.
 *
 * NÃO é @Transactional: o que está em teste é justamente a transação de cada matrícula.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class BillingJobFailureTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private PlanRepository planRepository;

    @Autowired
    private MembershipRepository membershipRepository;

    @Autowired
    private BillingJob billingJob;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private ChargeRepository chargeRepository;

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

    @AfterEach
    void cleanUp() {
        for (String table : new String[] {"charges", "memberships", "plans", "students", "users"}) {
            jdbcTemplate.update("delete from " + table);
        }
    }

    @Test
    void aFalhaDeUmaMatriculaNaoAtrapalhaAsOutras() {
        LocalDate start = LocalDate.of(2027, 2, 28);
        UUID maria = enroll("maria", "529.982.247-25", start).getId();
        UUID joao = enroll("joao", "111.444.777-35", start).getId();
        doThrow(new DataIntegrityViolationException("falha de propósito")).when(chargeRepository)
                .save(argThat(charge -> charge != null && charge.getMembershipId().equals(maria) && charge.getDueDate().isAfter(start)));

        billingJob.run();

        assertThat(chargeRepository.findAll()).hasSize(2)
                .allSatisfy(charge -> assertThat(charge.getMembershipId()).isEqualTo(joao));
    }

    // ------------------------------------------------------------------ apoio

    private Membership enroll(String name, String cpf, LocalDate startsOn) {
        User user = userRepository.save(User.invite(name, new Email(name + "@gymapp.com"), Role.STUDENT));
        Student student = studentRepository.save(Student.register(user.getId(), new Cpf(cpf), null, null, null));
        return membershipRepository.save(Membership.start(student.getId(), plan, startsOn, startsOn));
    }
}
