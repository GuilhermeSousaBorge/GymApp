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

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * B15, passo 3: histórico de matrículas do aluno (só ADMIN).
 *
 * GET /api/students/{id}/memberships → PageResponse<MembershipResponse>, da mais nova para a mais antiga
 * 404 STUDENT_NOT_FOUND se o aluno não existe (lista vazia é "existe, mas nunca se matriculou")
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class MembershipHistoryTest {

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
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private UUID maria;
    private UUID joao;
    private Plan plan;

    @BeforeEach
    void setUp() {
        maria = student("maria@gymapp.com", "529.982.247-25");
        joao = student("joao@gymapp.com", "111.444.777-35");
        plan = planRepository.save(Plan.create("Trimestral", new Money(27000), 3));
        entityManager.flush();
    }

    @Test
    void mostraSoAsDoAlunoDaMaisNovaParaAMaisAntiga() throws Exception {
        insert(maria, "CANCELLED", 25000, "2026-01-05", "2026-04-05");
        insert(maria, "ACTIVE", 27000, "2026-08-01", null);
        insert(maria, "CANCELLED", 26000, "2026-05-01", "2026-07-01");
        insert(joao, "ACTIVE", 27000, "2026-12-01", null);

        history(maria, Role.ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].startsOn").value(contains("2026-08-01", "2026-05-01", "2026-01-05")))
                .andExpect(jsonPath("$.content[*].priceCents").value(contains(27000, 26000, 25000)))
                .andExpect(jsonPath("$.content[0].planName").value("Trimestral"))
                .andExpect(jsonPath("$.content[1].endsOn").value("2026-07-01"))
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void semMatriculaVoltaListaVazia() throws Exception {
        history(maria, Role.ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void alunoInexistenteVolta404() throws Exception {
        history(UUID.randomUUID(), Role.ADMIN)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
    }

    @Test
    void soAdminVe() throws Exception {
        history(maria, Role.INSTRUCTOR).andExpect(status().isForbidden());
        history(maria, Role.STUDENT).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ apoio

    private ResultActions history(UUID studentId, Role role) throws Exception {
        User user = User.invite("Logado", new Email("logado@gymapp.com"), role);
        return mockMvc.perform(get("/api/students/{id}/memberships", studentId)
                .cookie(new Cookie("access_token", tokenService.createAccessToken(user))));
    }

    private UUID student(String email, String cpf) {
        User user = userRepository.save(User.invite("Aluno", new Email(email), Role.STUDENT));
        return studentRepository.save(Student.register(user.getId(), new Cpf(cpf), null, null, null)).getId();
    }

    /** direto na tabela: datas passadas e canceladas não dá para criar pela API */
    private void insert(UUID studentId, String status, long cents, String startsOn, String endsOn) {
        jdbcTemplate.update("""
                insert into memberships (id, student_id, plan_id, status, price_cents, period_months, starts_on, ends_on)
                values (?, ?, ?, ?, ?, 3, ?::date, ?::date)
                """, UUID.randomUUID(), studentId, plan.getId(), status, cents, startsOn, endsOn);
    }
}
