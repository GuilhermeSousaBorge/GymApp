package com.gymapp.memberships;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.TokenService;
import com.gymapp.auth.User;
import com.gymapp.auth.UserRepository;
import com.gymapp.auth.UserStatus;
import com.gymapp.people.Student;
import com.gymapp.people.StudentRepository;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * B16, passo 4: desativar o aluno cancela a matrícula dele.
 *
 * O módulo people não conhece memberships. Ele publica o evento StudentDeactivated,
 * e o memberships escuta. A rota é a mesma de antes: POST /api/students/{id}/deactivate.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class StudentDeactivatedTest {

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
    void desativarOAlunoCancelaAMatriculaERegistraQuemDesativou() throws Exception {
        deactivate(student.getId()).andExpect(status().isNoContent());

        refresh();
        assertThat(userRepository.findById(maria.getId()).orElseThrow().getStatus()).isEqualTo(UserStatus.INACTIVE);
        Membership saved = membershipRepository.findById(membership.getId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(MembershipStatus.CANCELLED);
        assertThat(saved.getEndsOn()).isEqualTo(TODAY);
        assertThat(auditLogRepository.findAll()).singleElement().satisfies(log -> {
            assertThat(log.getActorId()).isEqualTo(admin.getId());
            assertThat(log.getEntityId()).isEqualTo(membership.getId());
            assertThat(log.getReason()).isEqualTo("Aluno desativado");
        });
    }

    @Test
    void naoMexeNaMatriculaDosOutros() throws Exception {
        User joao = userRepository.save(User.invite("João", new Email("joao@gymapp.com"), Role.STUDENT));
        Student other = studentRepository.save(Student.register(joao.getId(), new Cpf("111.444.777-35"), null, null, null));
        Membership his = membershipRepository.save(Membership.start(other.getId(), plan, TODAY, TODAY));

        deactivate(student.getId()).andExpect(status().isNoContent());

        refresh();
        assertThat(membershipRepository.findById(his.getId()).orElseThrow().getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    }

    @Test
    void alunoSemMatriculaAtivaTambemPodeSerDesativado() throws Exception {
        // a segunda vez encontra a matrícula já cancelada: continua 204, sem registrar de novo
        deactivate(student.getId()).andExpect(status().isNoContent());
        deactivate(student.getId()).andExpect(status().isNoContent());

        assertThat(auditLogRepository.count()).isEqualTo(1);
    }

    // ------------------------------------------------------------------ apoio

    private ResultActions deactivate(UUID studentId) throws Exception {
        return mockMvc.perform(post("/api/students/{id}/deactivate", studentId).with(csrf()).cookie(cookieOf(admin)));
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
