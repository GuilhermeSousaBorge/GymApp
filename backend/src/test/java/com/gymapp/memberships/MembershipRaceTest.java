package com.gymapp.memberships;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.User;
import com.gymapp.auth.UserRepository;
import com.gymapp.people.Student;
import com.gymapp.people.StudentRepository;
import com.gymapp.shared.domain.Cpf;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.domain.Money;
import com.gymapp.shared.error.ConflictException;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * B15, passo 4: dois cliques em "Matricular" ao mesmo tempo.
 *
 * Os dois pedidos olham o banco, não veem matrícula ativa e tentam gravar. O índice parcial
 * da V3 barra o segundo, e o service precisa transformar esse erro em 409 ALREADY_ENROLLED.
 *
 * NÃO é @Transactional: a corrida precisa de duas transações de verdade. Por isso limpa no fim.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class MembershipRaceTest {

    @Autowired
    private MembershipService membershipService;

    @Autowired
    private MembershipRepository membershipRepository;

    @Autowired
    private PlanRepository planRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transaction;

    private User maria;
    private Student student;
    private Plan plan;

    @BeforeEach
    void setUp() {
        maria = userRepository.save(User.invite("Maria", new Email("maria@gymapp.com"), Role.STUDENT));
        student = studentRepository.save(Student.register(maria.getId(), new Cpf("529.982.247-25"), null, null, null));
        plan = planRepository.save(Plan.create("Trimestral", new Money(27000), 3));
    }

    @AfterEach
    void cleanUp() {
        // desde o B17, matricular também grava uma mensalidade
        jdbcTemplate.update("delete from charges");
        membershipRepository.deleteAll();
        planRepository.deleteById(plan.getId());
        studentRepository.deleteById(student.getId());
        userRepository.deleteById(maria.getId());
    }

    @Test
    void oSegundoPedidoSimultaneoVira409() {
        CompletableFuture<MembershipResponse> second = transaction.execute(tx -> {
            // o primeiro pedido já gravou, mas ainda não confirmou: ninguém mais enxerga essa linha
            jdbcTemplate.update("""
                    insert into memberships (id, student_id, plan_id, status, price_cents, period_months, starts_on)
                    values (?, ?, ?, 'ACTIVE', 27000, 3, current_date)
                    """, UUID.randomUUID(), student.getId(), plan.getId());

            CompletableFuture<MembershipResponse> other = CompletableFuture.supplyAsync(
                    () -> membershipService.enroll(new CreateMembershipRequest(student.getId(), plan.getId(), null)));
            // espera o segundo passar pela checagem e ficar preso no índice
            waitUntilBlockedOrDone(other);
            return other;
        });

        // aqui o primeiro confirmou, e o índice recusa o segundo
        assertThatThrownBy(() -> second.get(10, TimeUnit.SECONDS))
                .cause()
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "ALREADY_ENROLLED");
        assertThat(membershipRepository.count()).isEqualTo(1);
    }

    private void waitUntilBlockedOrDone(CompletableFuture<?> other) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (!other.isDone() && System.nanoTime() < deadline) {
            Integer blocked = jdbcTemplate.queryForObject(
                    "select count(*) from pg_locks where not granted", Integer.class);
            if (blocked != null && blocked > 0) return;
            Thread.onSpinWait();
        }
    }
}
