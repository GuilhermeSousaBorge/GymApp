package com.gymapp.memberships;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * B15, passo 2: matricular (só ADMIN).
 *
 * POST /api/memberships { studentId, planId, startsOn? } → 201 com MembershipResponse
 *
 * 400 VALIDATION_ERROR (sem aluno ou plano), INVALID_START_DATE
 * 404 STUDENT_NOT_FOUND, PLAN_NOT_FOUND
 * 409 STUDENT_INACTIVE, PLAN_INACTIVE, ALREADY_ENROLLED
 *
 * O relógio do teste está parado em 09/01/2027, 21:30 em São Paulo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class MembershipEnrollTest {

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

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @TestBean
    private Clock clock;

    /** 00:30 do dia 10 em UTC ainda são 21:30 do dia 9 em São Paulo */
    static Clock clock() {
        return Clock.fixed(Instant.parse("2027-01-10T00:30:00Z"), ZoneId.of("America/Sao_Paulo"));
    }

    private User maria;
    private Student student;
    private Plan plan;

    @BeforeEach
    void setUp() {
        maria = userRepository.save(User.invite("Maria", new Email("maria@gymapp.com"), Role.STUDENT));
        student = studentRepository.save(Student.register(maria.getId(), new Cpf("529.982.247-25"), null, null, null));
        plan = planRepository.save(Plan.create("Trimestral", new Money(27000), 3));
        entityManager.flush();
    }

    @Test
    void matriculaComDataFutura() throws Exception {
        // a Maria ainda não definiu a senha (PENDING), e mesmo assim pode ser matriculada
        enroll(student.getId(), plan.getId(), "2027-02-01")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(student.getId().toString()))
                .andExpect(jsonPath("$.planId").value(plan.getId().toString()))
                .andExpect(jsonPath("$.planName").value("Trimestral"))
                .andExpect(jsonPath("$.priceCents").value(27000))
                .andExpect(jsonPath("$.periodMonths").value(3))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.startsOn").value("2027-02-01"))
                .andExpect(jsonPath("$.endsOn").value(nullValue()));

        refresh();
        assertThat(membershipRepository.count()).isEqualTo(1);
    }

    @Test
    void semDataComecaHojeEmSaoPaulo() throws Exception {
        // LocalDate.now() sem o Clock daria o dia de verdade; em UTC daria 10/01
        enroll(student.getId(), plan.getId(), null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.startsOn").value("2027-01-09"));
    }

    @Test
    void ontemVolta400() throws Exception {
        enroll(student.getId(), plan.getId(), "2027-01-08")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_START_DATE"));
    }

    @Test
    void semAlunoOuPlanoVolta400() throws Exception {
        send(Role.ADMIN, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[?(@.field == 'studentId')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'planId')]").exists());
    }

    @Test
    void alunoOuPlanoInexistenteVolta404() throws Exception {
        enroll(UUID.randomUUID(), plan.getId(), null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
        enroll(student.getId(), UUID.randomUUID(), null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PLAN_NOT_FOUND"));
    }

    @Test
    void alunoInativoVolta409() throws Exception {
        maria.deactivate();
        entityManager.flush();

        enroll(student.getId(), plan.getId(), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STUDENT_INACTIVE"));
        assertThat(membershipRepository.count()).isZero();
    }

    @Test
    void planoInativoVolta409() throws Exception {
        plan.deactivate();
        entityManager.flush();

        enroll(student.getId(), plan.getId(), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLAN_INACTIVE"));
    }

    @Test
    void segundaMatriculaAtivaVolta409() throws Exception {
        enroll(student.getId(), plan.getId(), null).andExpect(status().isCreated());

        enroll(student.getId(), plan.getId(), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_ENROLLED"));
        assertThat(membershipRepository.count()).isEqualTo(1);
    }

    @Test
    void matriculaCanceladaNaoImpedeOutra() throws Exception {
        // cancelar só chega no B16, então a cancelada entra direto na tabela
        jdbcTemplate.update("""
                insert into memberships (id, student_id, plan_id, status, price_cents, period_months, starts_on, ends_on)
                values (?, ?, ?, 'CANCELLED', 27000, 3, '2026-06-01', '2026-09-01')
                """, UUID.randomUUID(), student.getId(), plan.getId());

        enroll(student.getId(), plan.getId(), null).andExpect(status().isCreated());
    }

    @Test
    void soAdminMatricula() throws Exception {
        String body = "{ \"studentId\": \"%s\", \"planId\": \"%s\" }".formatted(student.getId(), plan.getId());

        send(Role.INSTRUCTOR, body).andExpect(status().isForbidden());
        send(Role.STUDENT, body).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ apoio

    private ResultActions enroll(UUID studentId, UUID planId, String startsOn) throws Exception {
        String date = startsOn == null ? "null" : "\"" + startsOn + "\"";
        return send(Role.ADMIN, "{ \"studentId\": \"%s\", \"planId\": \"%s\", \"startsOn\": %s }".formatted(studentId, planId, date));
    }

    private ResultActions send(Role role, String body) throws Exception {
        User user = User.invite("Logado", new Email("logado@gymapp.com"), role);
        return mockMvc.perform(post("/api/memberships").with(csrf())
                .cookie(new Cookie("access_token", tokenService.createAccessToken(user)))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** grava o que está pendente e esquece o cache do JPA: a próxima leitura vem do banco */
    private void refresh() {
        entityManager.flush();
        entityManager.clear();
    }
}
