package com.gymapp.memberships;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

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

import jakarta.servlet.http.Cookie;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * B16, passo 5: tudo ou nada.
 *
 * Aqui a auditoria falha de propósito: o admin do token não existe na tabela users, e a
 * chave estrangeira de audit_log recusa a linha. Se o registro não entra, a ação também não pode valer:
 * não existe cancelamento sem autor, nem aluno desativado com a matrícula ainda ativa.
 *
 * NÃO é @Transactional: quem precisa desfazer é a transação do service, e não a do teste.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class MembershipCancelTransactionTest {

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

    private static final LocalDate TODAY = LocalDate.now();

    private User maria;
    private Student student;
    private Plan plan;
    private Membership membership;

    @BeforeEach
    void setUp() {
        maria = userRepository.save(User.invite("Maria", new Email("maria@gymapp.com"), Role.STUDENT));
        student = studentRepository.save(Student.register(maria.getId(), new Cpf("529.982.247-25"), null, null, null));
        plan = planRepository.save(Plan.create("Trimestral", new Money(27000), 3));
        membership = membershipRepository.save(Membership.start(student.getId(), plan, TODAY, TODAY));
    }

    @AfterEach
    void cleanUp() {
        auditLogRepository.deleteAll();
        membershipRepository.deleteAll();
        planRepository.deleteById(plan.getId());
        studentRepository.deleteById(student.getId());
        userRepository.deleteById(maria.getId());
    }

    @Test
    void semAuditoriaOCancelamentoNaoVale() {
        assertAuditFails(post("/api/memberships/{id}/cancel", membership.getId())
                .contentType(MediaType.APPLICATION_JSON).content("{ \"reason\": \"Mudou de cidade\" }"));

        assertThat(savedMembership().getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    }

    @Test
    void semAuditoriaOAlunoNaoEDesativado() {
        assertAuditFails(post("/api/students/{id}/deactivate", student.getId()));

        assertThat(savedMembership().getStatus()).isEqualTo(MembershipStatus.ACTIVE);
        // INACTIVE aqui quer dizer que o listener rodou depois do commit
        assertThat(userRepository.findById(maria.getId()).orElseThrow().getStatus()).isEqualTo(UserStatus.PENDING);
    }

    // ------------------------------------------------------------------ apoio

    private void assertAuditFails(MockHttpServletRequestBuilder request) {
        User ghost = User.invite("Não gravado", new Email("fantasma@gymapp.com"), Role.ADMIN);
        Cookie cookie = new Cookie("access_token", tokenService.createAccessToken(ghost));

        assertThatThrownBy(() -> mockMvc.perform(request.with(csrf()).cookie(cookie)))
                .hasCauseInstanceOf(DataIntegrityViolationException.class);
    }

    private Membership savedMembership() {
        return membershipRepository.findById(membership.getId()).orElseThrow();
    }
}
