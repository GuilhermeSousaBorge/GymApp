package com.gymapp.memberships;

import static org.assertj.core.api.Assertions.assertThat;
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
import com.gymapp.shared.audit.AuditAction;
import com.gymapp.shared.audit.AuditLogRepository;
import com.gymapp.shared.domain.Cpf;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.domain.Money;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * B16, passo 3: cancelar pela API (só ADMIN).
 *
 * POST /api/memberships/{id}/cancel { reason } → 204
 *
 * 400 VALIDATION_ERROR (sem motivo, ou motivo com mais de 500 caracteres)
 * 404 MEMBERSHIP_NOT_FOUND
 * 409 MEMBERSHIP_ALREADY_CANCELLED
 *
 * Cada cancelamento grava UMA linha na auditoria, com o autor vindo do token.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class MembershipCancelApiTest {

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
    private AuditLogRepository auditLogRepository;

    @Autowired
    private EntityManager entityManager;

    @TestBean
    private Clock clock;

    /** 00:30 do dia 10 em UTC ainda são 21:30 do dia 9 em São Paulo */
    static Clock clock() {
        return Clock.fixed(Instant.parse("2027-01-10T00:30:00Z"), ZoneId.of("America/Sao_Paulo"));
    }

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 9);

    private User admin;
    private User maria;
    private Student student;
    private Plan plan;
    private Membership membership;

    @BeforeEach
    void setUp() {
        admin = userRepository.save(User.invite("Recepção", new Email("recepcao@gymapp.com"), Role.ADMIN));
        maria = userRepository.save(User.invite("Maria", new Email("maria@gymapp.com"), Role.STUDENT));
        student = studentRepository.save(Student.register(maria.getId(), new Cpf("529.982.247-25"), null, null, null));
        plan = planRepository.save(Plan.create("Trimestral", new Money(27000), 3));
        membership = membershipRepository.save(Membership.start(student.getId(), plan, TODAY, TODAY));
        entityManager.flush();
    }

    @Test
    void cancelaERegistraQuemFez() throws Exception {
        cancel(membership.getId(), admin, "Mudou de cidade").andExpect(status().isNoContent());

        refresh();
        Membership saved = membershipRepository.findById(membership.getId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(MembershipStatus.CANCELLED);
        assertThat(saved.getEndsOn()).isEqualTo(TODAY);
        assertThat(auditLogRepository.findAll()).singleElement().satisfies(log -> {
            assertThat(log.getActorId()).isEqualTo(admin.getId());
            assertThat(log.getAction()).isEqualTo(AuditAction.MEMBERSHIP_CANCELLED);
            assertThat(log.getEntityId()).isEqualTo(membership.getId());
            assertThat(log.getReason()).isEqualTo("Mudou de cidade");
        });
    }

    @Test
    void oAutorVemDoTokenENaoDoCorpo() throws Exception {
        send(membership.getId(), admin, "{ \"reason\": \"Teste\", \"actorId\": \"%s\" }".formatted(maria.getId()))
                .andExpect(status().isNoContent());

        refresh();
        assertThat(auditLogRepository.findAll()).singleElement()
                .satisfies(log -> assertThat(log.getActorId()).isEqualTo(admin.getId()));
    }

    @Test
    void cancelarDuasVezesVolta409ENaoRegistraDeNovo() throws Exception {
        cancel(membership.getId(), admin, "Mudou de cidade").andExpect(status().isNoContent());

        cancel(membership.getId(), admin, "De novo")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBERSHIP_ALREADY_CANCELLED"));
        assertThat(auditLogRepository.count()).isEqualTo(1);
    }

    @Test
    void depoisDeCancelarPodeMatricularDeNovo() throws Exception {
        cancel(membership.getId(), admin, "Trocar de plano").andExpect(status().isNoContent());

        mockMvc.perform(post("/api/memberships").with(csrf()).cookie(cookieOf(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"studentId\": \"%s\", \"planId\": \"%s\" }".formatted(student.getId(), plan.getId())))
                .andExpect(status().isCreated());
        assertThat(membershipRepository.count()).isEqualTo(2);
    }

    @Test
    void semMotivoOuMotivoGrandeDemaisVolta400() throws Exception {
        for (String reason : new String[] {"", "   ", "a".repeat(501)}) {
            cancel(membership.getId(), admin, reason)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors[?(@.field == 'reason')]").exists());
        }
        send(membership.getId(), admin, "{}").andExpect(status().isBadRequest());
    }

    @Test
    void matriculaInexistenteVolta404() throws Exception {
        cancel(UUID.randomUUID(), admin, "Teste")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBERSHIP_NOT_FOUND"));
    }

    @Test
    void soAdminCancela() throws Exception {
        User carlos = User.invite("Carlos", new Email("carlos@gymapp.com"), Role.INSTRUCTOR);

        cancel(membership.getId(), carlos, "Teste").andExpect(status().isForbidden());
        cancel(membership.getId(), maria, "Teste").andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ apoio

    private ResultActions cancel(UUID id, User user, String reason) throws Exception {
        return send(id, user, "{ \"reason\": \"%s\" }".formatted(reason));
    }

    private ResultActions send(UUID id, User user, String body) throws Exception {
        return mockMvc.perform(post("/api/memberships/{id}/cancel", id).with(csrf()).cookie(cookieOf(user))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** grava o que está pendente e esquece o cache do JPA: a próxima leitura vem do banco */
    private void refresh() {
        entityManager.flush();
        entityManager.clear();
    }

    private Cookie cookieOf(User user) {
        return new Cookie("access_token", tokenService.createAccessToken(user));
    }
}
