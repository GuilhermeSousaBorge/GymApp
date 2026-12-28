package com.gymapp.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.TokenService;
import com.gymapp.auth.User;
import com.gymapp.auth.UserRepository;
import com.gymapp.memberships.MembershipRepository;
import com.gymapp.memberships.Plan;
import com.gymapp.memberships.PlanRepository;
import com.gymapp.people.Student;
import com.gymapp.people.StudentRepository;
import com.gymapp.shared.domain.Cpf;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.domain.Money;

import jakarta.servlet.http.Cookie;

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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * B17, passo 5: se a cobrança falhar, a matrícula não fica gravada.
 *
 * O repository das mensalidades é trocado por um que sempre falha ao gravar, com a mesma exceção
 * que o banco daria. Ela não pode virar "aluno já matriculado" (409): seria mentira.
 *
 * NÃO é @Transactional: quem precisa desfazer é a transação do service, e não a do teste.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class FirstChargeTransactionTest {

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

    @MockitoBean
    private ChargeRepository chargeRepository;

    private User admin;
    private User maria;
    private Student student;
    private Plan plan;

    @BeforeEach
    void setUp() {
        admin = userRepository.save(User.invite("Recepção", new Email("recepcao@gymapp.com"), Role.ADMIN));
        maria = userRepository.save(User.invite("Maria", new Email("maria@gymapp.com"), Role.STUDENT));
        student = studentRepository.save(Student.register(maria.getId(), new Cpf("529.982.247-25"), null, null, null));
        plan = planRepository.save(Plan.create("Trimestral", new Money(27000), 3));

        when(chargeRepository.save(any())).thenThrow(new DataIntegrityViolationException("falha de propósito"));
        when(chargeRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("falha de propósito"));
    }

    @AfterEach
    void cleanUp() {
        membershipRepository.deleteAll();
        planRepository.deleteById(plan.getId());
        studentRepository.deleteById(student.getId());
        userRepository.deleteById(maria.getId());
        userRepository.deleteById(admin.getId());
    }

    @Test
    void semCobrancaAMatriculaNaoVale() {
        Cookie cookie = new Cookie("access_token", tokenService.createAccessToken(admin));

        assertThatThrownBy(() -> mockMvc.perform(post("/api/memberships").with(csrf()).cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ \"studentId\": \"%s\", \"planId\": \"%s\" }".formatted(student.getId(), plan.getId()))))
                .hasRootCauseMessage("falha de propósito");

        assertThat(membershipRepository.count()).isZero();
    }
}
