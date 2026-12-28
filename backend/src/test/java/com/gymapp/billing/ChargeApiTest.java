package com.gymapp.billing;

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
import com.gymapp.memberships.Membership;
import com.gymapp.memberships.MembershipRepository;
import com.gymapp.memberships.Plan;
import com.gymapp.memberships.PlanRepository;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * B18, passos 2 e 3: dar baixa, cancelar e desfazer pela API. Só ADMIN.
 *
 *   POST /api/charges/{id}/pay     { method, paidOn? } -> 204
 *   POST /api/charges/{id}/cancel  { reason }          -> 204
 *   POST /api/charges/{id}/reopen  { reason }          -> 204
 *
 * As três vão para a auditoria. A mensalidade do teste venceu ontem.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class ChargeApiTest {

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
    private EntityManager entityManager;

    @TestBean
    private Clock clock;

    /** 00:30 do dia 10 em UTC ainda são 21:30 do dia 9 em São Paulo */
    static Clock clock() {
        return Clock.fixed(Instant.parse("2027-01-10T00:30:00Z"), ZoneId.of("America/Sao_Paulo"));
    }

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 9);

    private User admin;
    private Student student;
    private Plan plan;
    private Membership membership;
    private Charge charge;

    @BeforeEach
    void setUp() {
        admin = userRepository.save(User.invite("Recepção", new Email("recepcao@gymapp.com"), Role.ADMIN));
        User maria = userRepository.save(User.invite("Maria", new Email("maria@gymapp.com"), Role.STUDENT));
        student = studentRepository.save(Student.register(maria.getId(), new Cpf("529.982.247-25"), null, null, null));
        plan = planRepository.save(Plan.create("Trimestral", new Money(27000), 3));
        LocalDate january = LocalDate.of(2027, 1, 1);
        membership = membershipRepository.save(Membership.start(student.getId(), plan, january, january));
        charge = chargeRepository.save(Charge.issue(membership.getId(), new Money(27000), TODAY.minusDays(1)));
        entityManager.flush();
    }

    // ------------------------------------------------------------------ passo 2: baixa

    @Test
    void baixaRegistraQuemDeuEComoFoiPaga() throws Exception {
        send("pay", admin, "{ \"method\": \"PIX\", \"paidOn\": \"2027-01-08\" }").andExpect(status().isNoContent());

        Charge saved = saved();
        assertThat(saved.getStatus()).isEqualTo(ChargeStatus.PAID);
        assertThat(saved.getMethod()).isEqualTo(PaymentMethod.PIX);
        assertThat(saved.getPaidOn()).isEqualTo("2027-01-08");
        assertThat(auditLogRepository.findAll()).singleElement().satisfies(log -> {
            assertThat(log.getActorId()).isEqualTo(admin.getId());
            assertThat(log.getAction()).isEqualTo(AuditAction.CHARGE_PAID);
            assertThat(log.getEntityId()).isEqualTo(charge.getId());
            // desfazer a baixa apaga os dois da mensalidade: aqui eles ficam guardados
            assertThat(log.getReason()).isEqualTo("PIX em 2027-01-08");
        });
    }

    @Test
    void baixaSemDataValeHojeTambemNoRegistro() throws Exception {
        send("pay", admin, "{ \"method\": \"CASH\" }").andExpect(status().isNoContent());

        assertThat(saved().getPaidOn()).isEqualTo(TODAY);
        assertThat(auditLogRepository.findAll()).singleElement()
                .satisfies(log -> assertThat(log.getReason()).isEqualTo("CASH em " + TODAY));
    }

    @Test
    void baixaNoFuturoVolta400() throws Exception {
        send("pay", admin, "{ \"method\": \"PIX\", \"paidOn\": \"2027-01-10\" }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PAID_ON"));
        assertThat(auditLogRepository.count()).isZero();
    }

    @Test
    void baixaSemFormaDePagamentoVolta400() throws Exception {
        send("pay", admin, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[?(@.field == 'method')]").exists());
    }

    @Test
    void baixaDuasVezesVolta409ENaoRegistraDeNovo() throws Exception {
        send("pay", admin, "{ \"method\": \"PIX\" }").andExpect(status().isNoContent());

        send("pay", admin, "{ \"method\": \"CARD\" }")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CHARGE_NOT_OPEN"));
        assertThat(auditLogRepository.count()).isEqualTo(1);
    }

    // ------------------------------------------------------ passo 3: cancelar e desfazer

    @Test
    void cancelaERegistraOMotivo() throws Exception {
        send("cancel", admin, REASON).andExpect(status().isNoContent());

        assertThat(saved().getStatus()).isEqualTo(ChargeStatus.CANCELLED);
        assertThat(auditLogRepository.findAll()).singleElement().satisfies(log -> {
            assertThat(log.getActorId()).isEqualTo(admin.getId());
            assertThat(log.getAction()).isEqualTo(AuditAction.CHARGE_CANCELLED);
            assertThat(log.getReason()).isEqualTo("Lançada por engano");
        });
    }

    @Test
    void desfazerABaixaDeUmaVencidaVoltaParaAtrasada() throws Exception {
        send("pay", admin, "{ \"method\": \"PIX\" }").andExpect(status().isNoContent());
        send("reopen", admin, REASON).andExpect(status().isNoContent());

        Charge saved = saved();
        assertThat(saved.getStatus()).isEqualTo(ChargeStatus.OVERDUE);
        assertThat(saved.getPaidOn()).isNull();
        assertThat(auditLogRepository.findAll()).extracting("action")
                .containsExactlyInAnyOrder(AuditAction.CHARGE_PAID, AuditAction.CHARGE_REOPENED);
    }

    @Test
    void desfazerSemEstarPagaVolta409() throws Exception {
        send("reopen", admin, REASON)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CHARGE_NOT_PAID"));
    }

    @Test
    void cancelarEDesfazerPedemMotivo() throws Exception {
        for (String action : new String[] {"cancel", "reopen"}) {
            send(action, admin, "{ \"reason\": \"  \" }")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[?(@.field == 'reason')]").exists());
        }
    }

    @Test
    void mensalidadeInexistenteVolta404() throws Exception {
        for (String action : new String[] {"pay", "cancel", "reopen"}) {
            mockMvc.perform(request(UUID.randomUUID(), action, admin, "{ \"method\": \"PIX\", \"reason\": \"Teste\" }"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("CHARGE_NOT_FOUND"));
        }
    }

    @Test
    void soAdminMexeNasMensalidades() throws Exception {
        User carlos = User.invite("Carlos", new Email("carlos@gymapp.com"), Role.INSTRUCTOR);

        for (String action : new String[] {"pay", "cancel", "reopen"}) {
            send(action, carlos, "{ \"method\": \"PIX\", \"reason\": \"Teste\" }").andExpect(status().isForbidden());
        }
    }

    // ------------------------------------------------------------------ apoio

    private static final String REASON = "{ \"reason\": \"Lançada por engano\" }";

    private ResultActions send(String action, User user, String body) throws Exception {
        return mockMvc.perform(request(charge.getId(), action, user, body));
    }

    private MockHttpServletRequestBuilder request(UUID id, String action, User user, String body) {
        return post("/api/charges/{id}/{action}", id, action).with(csrf()).cookie(cookieOf(user))
                .contentType(MediaType.APPLICATION_JSON).content(body);
    }

    /** grava o que está pendente e esquece o cache do JPA: a leitura vem do banco */
    private Charge saved() {
        entityManager.flush();
        entityManager.clear();
        return chargeRepository.findById(charge.getId()).orElseThrow();
    }

    private Cookie cookieOf(User user) {
        return new Cookie("access_token", tokenService.createAccessToken(user));
    }
}
