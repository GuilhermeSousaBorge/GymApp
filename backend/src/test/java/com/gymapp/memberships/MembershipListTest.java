package com.gymapp.memberships;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.TokenService;
import com.gymapp.auth.User;
import com.gymapp.auth.UserRepository;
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
 * B20, já pronto na branch: a lista de matrículas da academia. Só ADMIN.
 *
 *   GET /api/memberships?status=&q=&page=&size=   em ordem de nome do aluno
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class MembershipListTest {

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
    private EntityManager entityManager;

    private static final LocalDate START = LocalDate.of(2027, 1, 9);

    private User admin;
    private User maria;
    private Plan plan;

    @BeforeEach
    void setUp() {
        admin = user("Recepção", "recepcao@gymapp.com", Role.ADMIN);
        maria = user("Maria Oliveira", "maria@gymapp.com", Role.STUDENT);
        plan = planRepository.save(Plan.create("Mensal", new Money(9000), 1));
        Student studentMaria = student(maria, "529.982.247-25");
        membership(studentMaria, START).cancel(START);
        entityManager.flush();
        membership(studentMaria, START.plusDays(1));
        membership(student(user("Bruno Reis", "bruno@gymapp.com", Role.STUDENT), "111.444.777-35"), START);
        entityManager.flush();
    }

    @Test
    void listaTodasEmOrdemDeNome() throws Exception {
        request(admin, "/api/memberships")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].studentName").value(contains("Bruno Reis", "Maria Oliveira", "Maria Oliveira")))
                .andExpect(jsonPath("$.content[*].status").value(contains("ACTIVE", "ACTIVE", "CANCELLED")))
                .andExpect(jsonPath("$.content[0].planName").value("Mensal"))
                .andExpect(jsonPath("$.content[0].priceCents").value(9000))
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void filtraPorStatusEPorParteDoNome() throws Exception {
        request(admin, "/api/memberships?status=ACTIVE&q=MARIA")
                .andExpect(jsonPath("$.content[*].startsOn").value(contains("2027-01-10")));
        request(admin, "/api/memberships?status=CANCELLED")
                .andExpect(jsonPath("$.content[*].endsOn").value(contains("2027-01-09")));
    }

    @Test
    void instrutorEAlunoRecebem403() throws Exception {
        request(user("Carlos", "carlos@gymapp.com", Role.INSTRUCTOR), "/api/memberships").andExpect(status().isForbidden());
        request(maria, "/api/memberships").andExpect(status().isForbidden());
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

    private ResultActions request(User actor, String url) throws Exception {
        return mockMvc.perform(get(url).cookie(new Cookie("access_token", tokenService.createAccessToken(actor))));
    }
}
