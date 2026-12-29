package com.gymapp.billing;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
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

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * B20, passos 1 e 2: a lista de mensalidades da academia. Só ADMIN.
 *
 *   GET /api/charges?status=&month=2027-01&q=&page=&size=
 *
 *   - os três filtros são opcionais e se somam
 *   - month é o mês do VENCIMENTO; q é parte do nome do aluno
 *   - em ordem de vencimento e, no mesmo dia, de nome
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class ChargeListTest {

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

        charge(deMaria, 9000, LocalDate.of(2027, 1, 31));
        charge(deBruno, 8000, LocalDate.of(2027, 1, 31));
        paid(deMaria, 9000, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 2));
        overdue(deBruno, 8000, LocalDate.of(2026, 12, 31));
        charge(deMaria, 9000, LocalDate.of(2027, 2, 1));
        entityManager.flush();
    }

    @Test
    void semFiltroListaTodasPeloVencimentoEDepoisPeloNome() throws Exception {
        request(admin, "/api/charges")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].dueDate")
                        .value(contains("2026-12-31", "2027-01-01", "2027-01-31", "2027-01-31", "2027-02-01")))
                .andExpect(jsonPath("$.content[*].studentName")
                        .value(contains("Bruno Reis", "Maria Oliveira", "Bruno Reis", "Maria Oliveira", "Maria Oliveira")))
                .andExpect(jsonPath("$.totalElements").value(5));
    }

    @Test
    void cadaLinhaTrazOAlunoEOPagamento() throws Exception {
        request(admin, "/api/charges?status=PAID")
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").isNotEmpty())
                .andExpect(jsonPath("$.content[0].studentId").value(deMaria.getStudentId().toString()))
                .andExpect(jsonPath("$.content[0].studentName").value("Maria Oliveira"))
                .andExpect(jsonPath("$.content[0].amountCents").value(9000))
                .andExpect(jsonPath("$.content[0].status").value("PAID"))
                .andExpect(jsonPath("$.content[0].paidOn").value("2027-01-02"))
                .andExpect(jsonPath("$.content[0].method").value("PIX"));
    }

    @Test
    void oMesVaiDoPrimeiroAoUltimoDia() throws Exception {
        request(admin, "/api/charges?month=2027-01")
                .andExpect(jsonPath("$.content[*].dueDate").value(contains("2027-01-01", "2027-01-31", "2027-01-31")));
    }

    @Test
    void buscaPorParteDoNomeSemDiferenciarMaiusculas() throws Exception {
        request(admin, "/api/charges?q=REIS")
                .andExpect(jsonPath("$.content[*].studentName").value(contains("Bruno Reis", "Bruno Reis")));
    }

    @Test
    void osFiltrosSeSomam() throws Exception {
        request(admin, "/api/charges?status=PENDING&month=2027-01&q=maria")
                .andExpect(jsonPath("$.content[*].dueDate").value(contains("2027-01-31")));
        request(admin, "/api/charges?status=OVERDUE&month=2027-01")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value(empty()));
    }

    @Test
    void respeitaPageESize() throws Exception {
        request(admin, "/api/charges?page=1&size=3")
                .andExpect(jsonPath("$.content[*].dueDate").value(contains("2027-01-31", "2027-02-01")))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void mesOuStatusInvalidoVolta400() throws Exception {
        request(admin, "/api/charges?month=2027-13").andExpect(status().isBadRequest());
        request(admin, "/api/charges?status=ATRASADA").andExpect(status().isBadRequest());
    }

    @Test
    void instrutorEAlunoRecebem403() throws Exception {
        request(user("Carlos", "carlos@gymapp.com", Role.INSTRUCTOR), "/api/charges").andExpect(status().isForbidden());
        request(maria, "/api/charges").andExpect(status().isForbidden());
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

    private ResultActions request(User actor, String url) throws Exception {
        return mockMvc.perform(get(url).cookie(new Cookie("access_token", tokenService.createAccessToken(actor))));
    }
}
