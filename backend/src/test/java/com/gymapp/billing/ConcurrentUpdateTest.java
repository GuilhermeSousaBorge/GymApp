package com.gymapp.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.TokenService;
import com.gymapp.auth.User;
import com.gymapp.auth.UserRepository;
import com.gymapp.memberships.Membership;
import com.gymapp.memberships.MembershipRepository;
import com.gymapp.memberships.Plan;
import com.gymapp.memberships.PlanRepository;
import com.gymapp.people.Student;
import com.gymapp.people.StudentRepository;
import com.gymapp.shared.audit.AuditLogRepository;
import com.gymapp.shared.domain.Cpf;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.domain.Money;

import jakarta.servlet.http.Cookie;

import java.time.Duration;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * B18, passo 4: dois atendentes mexem na mesma linha ao mesmo tempo.
 *
 * Os dois leram "em aberto", então a checagem da entidade deixa os dois passarem. Quem barra o
 * segundo é o @Version: a linha mudou desde a leitura, e a resposta vira 409 CONCURRENT_UPDATE.
 *
 * NÃO é @Transactional: a corrida precisa de duas transações de verdade. Por isso limpa no fim.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class ConcurrentUpdateTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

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
    private AuditLogRepository auditLogRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transaction;

    private static final LocalDate TODAY = LocalDate.now();

    private User admin;
    private User maria;
    private Student student;
    private Plan plan;
    private Membership membership;
    private Charge charge;

    @BeforeEach
    void setUp() {
        admin = userRepository.save(User.invite("Recepção", new Email("recepcao@gymapp.com"), Role.ADMIN));
        maria = userRepository.save(User.invite("Maria", new Email("maria@gymapp.com"), Role.STUDENT));
        student = studentRepository.save(Student.register(maria.getId(), new Cpf("529.982.247-25"), null, null, null));
        plan = planRepository.save(Plan.create("Trimestral", new Money(27000), 3));
        membership = membershipRepository.save(Membership.start(student.getId(), plan, TODAY, TODAY));
        charge = chargeRepository.save(Charge.issue(membership.getId(), new Money(27000), TODAY));
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from audit_log");
        jdbcTemplate.update("delete from charges");
        jdbcTemplate.update("delete from memberships");
        planRepository.deleteById(plan.getId());
        studentRepository.deleteById(student.getId());
        userRepository.deleteById(maria.getId());
        userRepository.deleteById(admin.getId());
    }

    @Test
    void aSegundaBaixaNaMesmaMensalidadeVolta409() throws Exception {
        MockHttpServletResponse second = whileSomeoneElseRuns(
                "update charges set status = 'PAID', method = 'CASH', paid_on = current_date, version = version + 1 where id = ?",
                charge.getId(),
                "/api/charges/%s/pay".formatted(charge.getId()), "{ \"method\": \"PIX\" }");

        assertThat(second.getStatus()).isEqualTo(409);
        assertThat(second.getContentAsString()).contains("CONCURRENT_UPDATE");
        // vale a primeira, e a segunda não deixa registro
        assertThat(chargeRepository.findById(charge.getId()).orElseThrow().getMethod()).isEqualTo(PaymentMethod.CASH);
        assertThat(auditLogRepository.count()).isZero();
    }

    @Test
    void oSegundoCancelamentoDaMesmaMatriculaVolta409() throws Exception {
        MockHttpServletResponse second = whileSomeoneElseRuns(
                "update memberships set status = 'CANCELLED', ends_on = current_date, version = version + 1 where id = ?",
                membership.getId(),
                "/api/memberships/%s/cancel".formatted(membership.getId()), "{ \"reason\": \"Mudou de cidade\" }");

        assertThat(second.getStatus()).isEqualTo(409);
        assertThat(second.getContentAsString()).contains("CONCURRENT_UPDATE");
        assertThat(auditLogRepository.count()).isZero();
    }

    // ------------------------------------------------------------------ apoio

    /** O primeiro atendente já gravou, mas ainda não confirmou. O segundo lê a linha antiga e fica esperando. */
    private MockHttpServletResponse whileSomeoneElseRuns(String sql, UUID id, String url, String body) throws Exception {
        CompletableFuture<MockHttpServletResponse> second = transaction.execute(tx -> {
            jdbcTemplate.update(sql, id);
            CompletableFuture<MockHttpServletResponse> other = CompletableFuture.supplyAsync(() -> send(url, body));
            waitUntilBlockedOrDone(other);
            return other;
        });
        return second.get(10, TimeUnit.SECONDS);
    }

    private MockHttpServletResponse send(String url, String body) {
        Cookie cookie = new Cookie("access_token", tokenService.createAccessToken(admin));
        try {
            return mockMvc.perform(post(url).with(csrf()).cookie(cookie)
                    .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn().getResponse();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void waitUntilBlockedOrDone(CompletableFuture<?> other) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (!other.isDone() && System.nanoTime() < deadline) {
            Integer blocked = jdbcTemplate.queryForObject("select count(*) from pg_locks where not granted", Integer.class);
            if (blocked != null && blocked > 0) return;
            Thread.onSpinWait();
        }
    }
}
