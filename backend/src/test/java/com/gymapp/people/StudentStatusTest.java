package com.gymapp.people;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.TokenService;
import com.gymapp.auth.User;
import com.gymapp.auth.UserRepository;
import com.gymapp.shared.domain.Email;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * B13: status do aluno nas respostas e reativar.
 *
 * status (PENDING, ACTIVE, INACTIVE) aparece em:
 *   - StudentResponse         (GET /api/students/{id} e as respostas de POST/PUT)
 *   - StudentSummaryResponse  (GET /api/students, do ADMIN e do INSTRUCTOR)
 *   - UserResponse            (instrutores: ver InstructorControllerTest)
 *
 * POST /api/students/{id}/reactivate   (só ADMIN)
 *   - com senha definida volta para ACTIVE; sem senha volta para PENDING
 *   - 204 No Content; chamar de novo continua 204 (idempotente)
 *   - 404 STUDENT_NOT_FOUND
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class StudentStatusTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private EntityManager entityManager;

    private UUID mariaId;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc.perform(post("/api/students").with(csrf()).cookie(cookieOf(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Maria Oliveira",
                                  "email": "maria@gymapp.com",
                                  "cpf": "529.982.247-25",
                                  "birthDate": "1995-03-10",
                                  "phone": "11999998888",
                                  "healthNotes": "Asma leve"
                                }
                                """))
                .andExpect(status().isCreated());
        mariaId = studentRepository.findAll().getFirst().getId();
    }

    // ------------------------------------------------------------------ status nas respostas

    @Test
    void cadastroEFichaMostramPendente() throws Exception {
        mockMvc.perform(get("/api/students/{id}", mariaId).cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void listaDoAdminMostraOStatus() throws Exception {
        mockMvc.perform(get("/api/students").cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("PENDING"));

        call("deactivate", mariaId, Role.ADMIN).andExpect(status().isNoContent());
        refresh();

        mockMvc.perform(get("/api/students").cookie(cookieOf(Role.ADMIN)))
                .andExpect(jsonPath("$.content[0].status").value("INACTIVE"));
    }

    @Test
    void listaDoInstrutorTambemMostraOStatus() throws Exception {
        User carlos = userRepository.save(User.invite("Carlos Instrutor", new Email("carlos@gymapp.com"), Role.INSTRUCTOR));
        studentRepository.findById(mariaId).orElseThrow().assignInstructor(carlos.getId());
        refresh();

        mockMvc.perform(get("/api/students").cookie(cookieOf(carlos)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("PENDING"));
    }

    // ------------------------------------------------------------------ reativar

    @Test
    void reativarAlunoComSenhaVoltaParaAtivo() throws Exception {
        maria().definePassword("{bcrypt}hash");
        call("deactivate", mariaId, Role.ADMIN).andExpect(status().isNoContent());
        refresh();

        call("reactivate", mariaId, Role.ADMIN).andExpect(status().isNoContent());
        refresh();

        mockMvc.perform(get("/api/students/{id}", mariaId).cookie(cookieOf(Role.ADMIN)))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void reativarAlunoSemSenhaVoltaParaPendente() throws Exception {
        call("deactivate", mariaId, Role.ADMIN).andExpect(status().isNoContent());
        refresh();

        call("reactivate", mariaId, Role.ADMIN).andExpect(status().isNoContent());
        // o flush daqui falha no CHECK da V1 se o status virar ACTIVE sem senha
        refresh();

        mockMvc.perform(get("/api/students/{id}", mariaId).cookie(cookieOf(Role.ADMIN)))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void reativarDuasVezesContinua204() throws Exception {
        call("reactivate", mariaId, Role.ADMIN).andExpect(status().isNoContent());
        call("reactivate", mariaId, Role.ADMIN).andExpect(status().isNoContent());
    }

    @Test
    void reativarAlunoInexistenteVolta404() throws Exception {
        call("reactivate", UUID.randomUUID(), Role.ADMIN)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
    }

    @Test
    void instrutorEAlunoNaoReativam() throws Exception {
        call("reactivate", mariaId, Role.INSTRUCTOR).andExpect(status().isForbidden());
        call("reactivate", mariaId, Role.STUDENT).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ apoio

    private ResultActions call(String action, UUID id, Role role) throws Exception {
        return mockMvc.perform(post("/api/students/{id}/" + action, id).with(csrf()).cookie(cookieOf(role)));
    }

    private User maria() {
        return userRepository.findByEmail(new Email("maria@gymapp.com")).orElseThrow();
    }

    /** grava o que está pendente e esquece o cache do JPA: a próxima leitura vem do banco */
    private void refresh() {
        entityManager.flush();
        entityManager.clear();
    }

    private Cookie cookieOf(Role role) {
        User user = User.invite("Logado", new Email("logado-" + role.name().toLowerCase() + "@gymapp.com"), role);
        return cookieOf(user);
    }

    private Cookie cookieOf(User user) {
        return new Cookie("access_token", tokenService.createAccessToken(user));
    }
}
