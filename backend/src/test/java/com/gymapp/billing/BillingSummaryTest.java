package com.gymapp.billing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.gymapp.shared.domain.Cpf;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.domain.Money;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * B20, passo 3: o resumo do mês, somado no banco. Só ADMIN.
 *
 *   GET /api/billing/summary?month=2027-01   (sem month: o mês de hoje)
 *
 *   - receivedCents: o que foi PAGO no mês, não importa quando vencia
 *   - pendingCents:  o que está PENDING e VENCE no mês
 *   - overdueCents:  tudo o que está OVERDUE, de qualquer mês
 *
 * No teste, hoje é 31 de janeiro de 2027. Cada valor é único, para a soma errada se denunciar.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class BillingSummaryTest {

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
    private EntityManager entityManager;

    @TestBean
    private Clock clock;

    /** 00:30 de 1º de fevereiro em UTC ainda são 21:30 de 31 de janeiro em São Paulo */
    static Clock clock() {
        return Clock.fixed(Instant.parse("2027-02-01T00:30:00Z"), ZoneId.of("America/Sao_Paulo"));
    }

    private User admin;
    private User maria;
    private Plan plan;
    private Membership deMaria;
    private Membership deBruno;

    @BeforeEach
    void setUp() {
        admin = user("Recepção", "recepcao@gymapp.com", Role.ADMIN);
        maria = user("Maria Oliveira", "maria@gymapp.com", Role.STUDENT);
        plan = planRepository.save(Plan.create("Mensal", new Money(9000), 1));
        deMaria = membership(student(maria, "529.982.247-25"), LocalDate.of(2026, 11, 1));
        deBruno = membership(student(user("Bruno Reis", "bruno@gymapp.com", Role.STUDENT), "111.444.777-35"), LocalDate.of(2026, 11, 1));
        entityManager.flush();
    }

    @Test
    void recebidoSomaPelaDataDoPagamento() throws Exception {
        paid(deMaria, 1, LocalDate.of(2026, 12, 20), LocalDate.of(2027, 1, 1));   // vencia em dezembro, conta em janeiro
        paid(deBruno, 20, LocalDate.of(2027, 1, 31), LocalDate.of(2027, 1, 31));
        paid(deMaria, 300, LocalDate.of(2027, 1, 1), LocalDate.of(2026, 12, 31)); // paga adiantada, conta em dezembro
        paid(deBruno, 4000, LocalDate.of(2027, 1, 20), LocalDate.of(2027, 2, 1));

        summary("?month=2027-01").andExpect(jsonPath("$.receivedCents").value(21));
        summary("?month=2026-12").andExpect(jsonPath("$.receivedCents").value(300));
    }

    @Test
    void aReceberSomaSoAsPendentesQueVencemNoMes() throws Exception {
        charge(deMaria, 1, LocalDate.of(2027, 2, 1));
        charge(deBruno, 20, LocalDate.of(2027, 2, 28));
        charge(deMaria, 300, LocalDate.of(2027, 1, 31));
        charge(deBruno, 4000, LocalDate.of(2027, 3, 1));
        overdue(deMaria, 50000, LocalDate.of(2027, 2, 10));
        cancelled(deBruno, 600000, LocalDate.of(2027, 2, 11));

        summary("?month=2027-02").andExpect(jsonPath("$.pendingCents").value(21));
    }

    @Test
    void atrasadoSomaTudoDeQualquerMes() throws Exception {
        overdue(deMaria, 1, LocalDate.of(2026, 11, 1));
        overdue(deBruno, 20, LocalDate.of(2027, 1, 30));
        charge(deMaria, 300, LocalDate.of(2027, 1, 31));

        summary("?month=2027-01").andExpect(jsonPath("$.overdueCents").value(21));
        summary("?month=2027-06").andExpect(jsonPath("$.overdueCents").value(21));
    }

    @Test
    void semNadaNoMesAsSomasSaoZero() throws Exception {
        // sum() de nenhuma linha devolve null no banco, e não 0
        summary("?month=2030-01")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2030-01"))
                .andExpect(jsonPath("$.receivedCents").value(0))
                .andExpect(jsonPath("$.pendingCents").value(0))
                .andExpect(jsonPath("$.overdueCents").value(0));
    }

    @Test
    void semMesUsaODeHojeEmSaoPaulo() throws Exception {
        charge(deMaria, 9000, LocalDate.of(2027, 1, 31));

        summary("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2027-01"))
                .andExpect(jsonPath("$.pendingCents").value(9000));
    }

    @Test
    void mesInvalidoVolta400() throws Exception {
        summary("?month=janeiro").andExpect(status().isBadRequest());
    }

    @Test
    void instrutorEAlunoRecebem403() throws Exception {
        request(user("Carlos", "carlos@gymapp.com", Role.INSTRUCTOR), "/api/billing/summary").andExpect(status().isForbidden());
        request(maria, "/api/billing/summary").andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ apoio

    private User user(String name, String email, Role role) {
        return userRepository.save(User.invite(name, new Email(email), role));
    }

    private Student student(User user, String cpf) {
        return studentRepository.save(Student.register(user.getId(), new Cpf(cpf), null, null, null));
    }

    private Membership membership(Student student, LocalDate startsOn) {
        return membershipRepository.save(Membership.start(student.getId(), plan, startsOn, startsOn));
    }

    private Charge charge(Membership membership, long cents, LocalDate dueDate) {
        return chargeRepository.save(Charge.issue(membership.getId(), new Money(cents), dueDate));
    }

    /** Vencida e já marcada pelo job. */
    private void overdue(Membership membership, long cents, LocalDate dueDate) {
        ReflectionTestUtils.setField(charge(membership, cents, dueDate), "status", ChargeStatus.OVERDUE);
    }

    private void paid(Membership membership, long cents, LocalDate dueDate, LocalDate paidOn) {
        charge(membership, cents, dueDate).pay(PaymentMethod.PIX, paidOn, paidOn);
    }

    private void cancelled(Membership membership, long cents, LocalDate dueDate) {
        charge(membership, cents, dueDate).cancel();
    }

    private ResultActions summary(String query) throws Exception {
        entityManager.flush();
        return request(admin, "/api/billing/summary" + query);
    }

    private ResultActions request(User actor, String url) throws Exception {
        return mockMvc.perform(get(url).cookie(new Cookie("access_token", tokenService.createAccessToken(actor))));
    }
}
