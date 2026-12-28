package com.gymapp.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
 * B17, passo 4: cancelar a matrícula cancela as mensalidades que AINDA VÃO vencer.
 * A que vence hoje e as atrasadas continuam devidas.
 *
 * Vale para os dois caminhos: cancelar a matrícula e desativar o aluno.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class ChargesOnCancelTest {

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

    /** 00:30 do dia 10 em UTC ainda são 21:30 do dia 9 em São Paulo */
    static Clock clock() {
        return Clock.fixed(Instant.parse("2027-01-10T00:30:00Z"), ZoneId.of("America/Sao_Paulo"));
    }

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 9);

    private User admin;
    private Student student;
    private Plan plan;
    private Membership membership;

    @BeforeEach
    void setUp() {
        admin = userRepository.save(User.invite("Recepção", new Email("recepcao@gymapp.com"), Role.ADMIN));
        User maria = userRepository.save(User.invite("Maria", new Email("maria@gymapp.com"), Role.STUDENT));
        student = studentRepository.save(Student.register(maria.getId(), new Cpf("529.982.247-25"), null, null, null));
        plan = planRepository.save(Plan.create("Trimestral", new Money(27000), 3));
        LocalDate january = LocalDate.of(2027, 1, 1);
        membership = membershipRepository.save(Membership.start(student.getId(), plan, january, january));
        entityManager.flush();
    }

    @Test
    void cancelaAsQueAindaVaoVencer() throws Exception {
        Charge tomorrow = charge(membership, TODAY.plusDays(1));
        Charge nextMonth = charge(membership, TODAY.plusMonths(1));

        cancelMembership();

        assertThat(statusOf(tomorrow)).isEqualTo(ChargeStatus.CANCELLED);
        assertThat(statusOf(nextMonth)).isEqualTo(ChargeStatus.CANCELLED);
    }

    @Test
    void aDeHojeEAAtrasadaContinuamDevidas() throws Exception {
        Charge yesterday = charge(membership, TODAY.minusDays(1));
        Charge today = charge(membership, TODAY);

        cancelMembership();

        assertThat(statusOf(yesterday)).isEqualTo(ChargeStatus.PENDING);
        assertThat(statusOf(today)).isEqualTo(ChargeStatus.PENDING);
    }

    @Test
    void desativarOAlunoTambemCancelaAsFuturas() throws Exception {
        Charge tomorrow = charge(membership, TODAY.plusDays(1));

        mockMvc.perform(post("/api/students/{id}/deactivate", student.getId()).with(csrf()).cookie(cookieOf(admin)))
                .andExpect(status().isNoContent());

        assertThat(statusOf(tomorrow)).isEqualTo(ChargeStatus.CANCELLED);
    }

    @Test
    void mensalidadeFuturaJaCanceladaNaoAtrapalha() throws Exception {
        // buscar todas as futuras, sem olhar o status, faria charge.cancel() devolver 409 aqui
        Charge cancelled = charge(membership, TODAY.plusDays(1));
        cancelled.cancel();

        cancelMembership();

        assertThat(statusOf(cancelled)).isEqualTo(ChargeStatus.CANCELLED);
    }

    @Test
    void naoMexeNasDeOutraMatricula() throws Exception {
        User joao = userRepository.save(User.invite("João", new Email("joao@gymapp.com"), Role.STUDENT));
        Student other = studentRepository.save(Student.register(joao.getId(), new Cpf("111.444.777-35"), null, null, null));
        Membership his = membershipRepository.save(Membership.start(other.getId(), plan, TODAY, TODAY));
        Charge hisCharge = charge(his, TODAY.plusDays(1));

        cancelMembership();

        assertThat(statusOf(hisCharge)).isEqualTo(ChargeStatus.PENDING);
    }

    // ------------------------------------------------------------------ apoio

    private Charge charge(Membership owner, LocalDate dueDate) {
        return chargeRepository.save(Charge.issue(owner.getId(), new Money(27000), dueDate));
    }

    private void cancelMembership() throws Exception {
        entityManager.flush();
        mockMvc.perform(post("/api/memberships/{id}/cancel", membership.getId()).with(csrf()).cookie(cookieOf(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{ \"reason\": \"Mudou de cidade\" }"))
                .andExpect(status().isNoContent());
    }

    /** grava o que está pendente e esquece o cache do JPA: a leitura vem do banco */
    private ChargeStatus statusOf(Charge charge) {
        UUID id = charge.getId();
        entityManager.flush();
        entityManager.clear();
        return chargeRepository.findById(id).orElseThrow().getStatus();
    }

    private Cookie cookieOf(User user) {
        return new Cookie("access_token", tokenService.createAccessToken(user));
    }
}
