package com.gymapp.memberships;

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
 * B20, passo 4: o aluno vê a própria matrícula. Só STUDENT.
 *
 *   GET /api/me/membership -> a ATIVA de quem está logado; sem nenhuma, 404 MEMBERSHIP_NOT_FOUND
 *
 * Não existe id na URL: quem é o aluno sai do token.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class MyMembershipTest {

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

    private User maria;
    private User bruno;
    private Student studentMaria;
    private Student studentBruno;
    private Plan plan;

    @BeforeEach
    void setUp() {
        maria = user("Maria Oliveira", "maria@gymapp.com", Role.STUDENT);
        bruno = user("Bruno Reis", "bruno@gymapp.com", Role.STUDENT);
        studentMaria = student(maria, "529.982.247-25");
        studentBruno = student(bruno, "111.444.777-35");
        plan = planRepository.save(Plan.create("Mensal", new Money(9000), 1));
        entityManager.flush();
    }

    @Test
    void cadaAlunoVeADele() throws Exception {
        Membership deMaria = membership(studentMaria, START);
        Membership deBruno = membership(studentBruno, START);
        entityManager.flush();

        request(maria, "/api/me/membership")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(deMaria.getId().toString()))
                .andExpect(jsonPath("$.planName").value("Mensal"))
                .andExpect(jsonPath("$.priceCents").value(9000))
                .andExpect(jsonPath("$.startsOn").value("2027-01-09"));
        request(bruno, "/api/me/membership").andExpect(jsonPath("$.id").value(deBruno.getId().toString()));
    }

    @Test
    void entreACanceladaEAAtivaDevolveAAtiva() throws Exception {
        membership(studentMaria, START).cancel(START);
        entityManager.flush();
        Membership ativa = membership(studentMaria, START);
        entityManager.flush();

        request(maria, "/api/me/membership").andExpect(jsonPath("$.id").value(ativa.getId().toString()));
    }

    @Test
    void semMatriculaAtivaVolta404() throws Exception {
        membership(studentMaria, START).cancel(START);
        entityManager.flush();

        request(maria, "/api/me/membership")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBERSHIP_NOT_FOUND"));
        request(bruno, "/api/me/membership").andExpect(status().isNotFound());
    }

    @Test
    void adminEInstrutorRecebem403() throws Exception {
        request(user("Recepção", "recepcao@gymapp.com", Role.ADMIN), "/api/me/membership").andExpect(status().isForbidden());
        request(user("Carlos", "carlos@gymapp.com", Role.INSTRUCTOR), "/api/me/membership").andExpect(status().isForbidden());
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
