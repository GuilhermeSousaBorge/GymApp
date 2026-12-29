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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * B20, passo 5: o aluno vê as próprias mensalidades. Só STUDENT.
 *
 *   GET /api/me/charges?page=&size= -> as de TODAS as matrículas dele, da mais nova para a mais antiga
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class MyChargesTest {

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
        charge(deBruno, 8000, LocalDate.of(2027, 1, 15));
        entityManager.flush();
    }

    @Test
    void veAsDeTodasAsMatriculasDaMaisNovaParaAMaisAntiga() throws Exception {
        paid(deMaria, 9000, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2));
        deMaria.cancel(LocalDate.of(2026, 12, 1));
        entityManager.flush();
        Membership nova = membershipRepository.save(
                Membership.start(deMaria.getStudentId(), plan, LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 10)));
        charge(nova, 9500, LocalDate.of(2027, 1, 10));
        charge(nova, 9500, LocalDate.of(2027, 2, 10));
        entityManager.flush();

        request(maria, "/api/me/charges")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].dueDate").value(contains("2027-02-10", "2027-01-10", "2026-11-01")))
                .andExpect(jsonPath("$.content[0].id").isNotEmpty())
                .andExpect(jsonPath("$.content[0].amountCents").value(9500))
                .andExpect(jsonPath("$.content[0].status").value("PENDING"))
                .andExpect(jsonPath("$.content[2].paidOn").value("2026-11-02"))
                .andExpect(jsonPath("$.content[2].method").value("PIX"));
    }

    @Test
    void naoVeAsDosOutros() throws Exception {
        request(maria, "/api/me/charges")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value(empty()))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void respeitaPageESize() throws Exception {
        charge(deMaria, 9000, LocalDate.of(2027, 1, 1));
        charge(deMaria, 9000, LocalDate.of(2027, 2, 1));
        charge(deMaria, 9000, LocalDate.of(2027, 3, 1));
        entityManager.flush();

        request(maria, "/api/me/charges?page=1&size=2")
                .andExpect(jsonPath("$.content[*].dueDate").value(contains("2027-01-01")))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void adminEInstrutorRecebem403() throws Exception {
        request(admin, "/api/me/charges").andExpect(status().isForbidden());
        request(user("Carlos", "carlos@gymapp.com", Role.INSTRUCTOR), "/api/me/charges").andExpect(status().isForbidden());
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

    private void paid(Membership membership, long cents, LocalDate dueDate, LocalDate paidOn) {
        charge(membership, cents, dueDate).pay(PaymentMethod.PIX, paidOn, paidOn);
    }

    private ResultActions request(User actor, String url) throws Exception {
        return mockMvc.perform(get(url).cookie(new Cookie("access_token", tokenService.createAccessToken(actor))));
    }
}
