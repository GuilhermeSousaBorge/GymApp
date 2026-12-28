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
 * B17, passo 3: matricular já gera a primeira mensalidade.
 *
 * O memberships não conhece billing. Ele publica um evento, e o billing escuta.
 * A rota é a mesma de antes: POST /api/memberships.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class FirstChargeTest {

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

    @BeforeEach
    void setUp() {
        admin = userRepository.save(User.invite("Recepção", new Email("recepcao@gymapp.com"), Role.ADMIN));
        User maria = userRepository.save(User.invite("Maria", new Email("maria@gymapp.com"), Role.STUDENT));
        student = studentRepository.save(Student.register(maria.getId(), new Cpf("529.982.247-25"), null, null, null));
        plan = planRepository.save(Plan.create("Trimestral", new Money(27000), 3));
        entityManager.flush();
    }

    @Test
    void matricularCriaAPrimeiraMensalidade() throws Exception {
        enroll("").andExpect(status().isCreated());

        refresh();
        Membership membership = membershipRepository.findAll().getFirst();
        assertThat(chargeRepository.findAll()).singleElement().satisfies(charge -> {
            assertThat(charge.getMembershipId()).isEqualTo(membership.getId());
            assertThat(charge.getAmount()).isEqualTo(new Money(27000));
            assertThat(charge.getDueDate()).isEqualTo(TODAY);
            assertThat(charge.getStatus()).isEqualTo(ChargeStatus.PENDING);
        });
    }

    @Test
    void aPrimeiraVenceNoInicioDaMatriculaENaoHoje() throws Exception {
        enroll(", \"startsOn\": \"2027-02-01\"").andExpect(status().isCreated());

        assertThat(chargeRepository.findAll()).singleElement()
                .satisfies(charge -> assertThat(charge.getDueDate()).isEqualTo("2027-02-01"));
    }

    @Test
    void matriculaRecusadaNaoCobra() throws Exception {
        enroll("").andExpect(status().isCreated());
        enroll("").andExpect(status().isConflict());

        assertThat(chargeRepository.count()).isEqualTo(1);
    }

    // ------------------------------------------------------------------ apoio

    private ResultActions enroll(String more) throws Exception {
        return mockMvc.perform(post("/api/memberships").with(csrf()).cookie(cookieOf(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ \"studentId\": \"%s\", \"planId\": \"%s\"%s }".formatted(student.getId(), plan.getId(), more)));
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
