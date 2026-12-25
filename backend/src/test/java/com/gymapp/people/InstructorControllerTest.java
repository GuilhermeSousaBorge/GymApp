package com.gymapp.people;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.RefreshTokenRepository;
import com.gymapp.auth.Role;
import com.gymapp.auth.TokenService;
import com.gymapp.auth.User;
import com.gymapp.auth.UserRepository;
import com.gymapp.auth.UserStatus;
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
import org.springframework.transaction.annotation.Transactional;

/**
 * B11 parte 4: instrutores (tudo só ADMIN).
 *
 * Instrutor não tem tabela própria: é um User com role INSTRUCTOR (decisão do B2).
 * Por isso o módulo people só orquestra e quem grava é o UserService.
 *
 * POST /api/instructors            { name, email } → 201 + Location + UserResponse
 *                                   (User INSTRUCTOR, PENDING, sem senha; 409 EMAIL_ALREADY_IN_USE)
 * GET  /api/instructors?q=          PageResponse<UserResponse>, só INSTRUCTOR, por nome, busca nome/e-mail
 * POST /api/instructors/{id}/deactivate → 204; id que não é instrutor → 404 INSTRUCTOR_NOT_FOUND
 * POST /api/instructors/{id}/reactivate → 204 (B13); id que não é instrutor → 404 INSTRUCTOR_NOT_FOUND
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class InstructorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void startEmpty() {
        studentRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    // ------------------------------------------------------------------ cadastrar

    @Test
    void adminCadastraInstrutor() throws Exception {
        mockMvc.perform(create("""
                        { "name": "Carlos Instrutor", "email": "Carlos@GymApp.com" }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Carlos Instrutor"))
                .andExpect(jsonPath("$.email").value("carlos@gymapp.com"))
                .andExpect(jsonPath("$.role").value("INSTRUCTOR"))
                .andExpect(header().string("Location", endsWith("/api/instructors/" + idOf("carlos@gymapp.com"))));

        User carlos = userRepository.findByEmail(new Email("carlos@gymapp.com")).orElseThrow();
        assertThat(carlos.getRole()).isEqualTo(Role.INSTRUCTOR);
        assertThat(carlos.getStatus()).isEqualTo(UserStatus.PENDING);
        assertThat(carlos.getPasswordHash()).isNull();
    }

    @Test
    void camposEmBrancoVoltam400() throws Exception {
        mockMvc.perform(create("""
                        { "name": "", "email": " " }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'email')]").exists());
    }

    @Test
    void emailInvalidoVolta400() throws Exception {
        mockMvc.perform(create("""
                        { "name": "Carlos Instrutor", "email": "nao-e-email" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_EMAIL"));
    }

    @Test
    void emailRepetidoVolta409() throws Exception {
        userRepository.save(User.invite("Já Existe", new Email("carlos@gymapp.com"), Role.STUDENT));

        mockMvc.perform(create("""
                        { "name": "Carlos Instrutor", "email": "carlos@gymapp.com" }
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_IN_USE"));
    }

    // ------------------------------------------------------------------ listar

    @Test
    void listaSoInstrutoresOrdenadosPorNome() throws Exception {
        save("Denise Instrutora", "denise@gymapp.com", Role.INSTRUCTOR);
        save("Carlos Instrutor", "carlos@gymapp.com", Role.INSTRUCTOR);
        save("Ana Aluna", "ana@gymapp.com", Role.STUDENT);
        save("Bruno Admin", "bruno@gymapp.com", Role.ADMIN);

        mockMvc.perform(get("/api/instructors").cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name").value(contains("Carlos Instrutor", "Denise Instrutora")))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.size").value(20));
    }

    @Test
    void buscaPorNomeOuEmail() throws Exception {
        save("Denise Instrutora", "denise@gymapp.com", Role.INSTRUCTOR);
        save("Carlos Instrutor", "carlos@outlook.com", Role.INSTRUCTOR);

        mockMvc.perform(get("/api/instructors").param("q", "DEN").cookie(cookieOf(Role.ADMIN)))
                .andExpect(jsonPath("$.content[*].name").value(contains("Denise Instrutora")));
        mockMvc.perform(get("/api/instructors").param("q", "outlook").cookie(cookieOf(Role.ADMIN)))
                .andExpect(jsonPath("$.content[*].name").value(contains("Carlos Instrutor")));
    }

    // ------------------------------------------------------------------ desativar

    @Test
    void adminDesativaInstrutor() throws Exception {
        User carlos = save("Carlos Instrutor", "carlos@gymapp.com", Role.INSTRUCTOR);

        mockMvc.perform(post("/api/instructors/{id}/deactivate", carlos.getId()).with(csrf()).cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isNoContent());

        entityManager.flush();
        entityManager.clear();
        assertThat(userRepository.findById(carlos.getId()).orElseThrow().getStatus()).isEqualTo(UserStatus.INACTIVE);
    }

    @Test
    void desativarQuemNaoEInstrutorVolta404() throws Exception {
        User ana = save("Ana Aluna", "ana@gymapp.com", Role.STUDENT);

        mockMvc.perform(post("/api/instructors/{id}/deactivate", ana.getId()).with(csrf()).cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INSTRUCTOR_NOT_FOUND"));
        mockMvc.perform(post("/api/instructors/{id}/deactivate", UUID.randomUUID()).with(csrf()).cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INSTRUCTOR_NOT_FOUND"));
    }

    // ------------------------------------------------------------------ quem não pode

    @Test
    void instrutorEAlunoNaoMexemEmInstrutores() throws Exception {
        for (Role role : new Role[] {Role.INSTRUCTOR, Role.STUDENT}) {
            mockMvc.perform(get("/api/instructors").cookie(cookieOf(role)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/instructors").with(csrf()).cookie(cookieOf(role))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ \"name\": \"Hack\", \"email\": \"hack@gymapp.com\" }"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void semLoginVolta401() throws Exception {
        mockMvc.perform(get("/api/instructors"))
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ apoio

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder create(String body) {
        return post("/api/instructors").with(csrf()).cookie(cookieOf(Role.ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private User save(String name, String email, Role role) {
        return userRepository.save(User.invite(name, new Email(email), role));
    }

    private UUID idOf(String email) {
        return userRepository.findByEmail(new Email(email)).orElseThrow().getId();
    }

    private Cookie cookieOf(Role role) {
        User user = User.invite("Logado", new Email("logado-" + role.name().toLowerCase() + "@gymapp.com"), role);
        return new Cookie("access_token", tokenService.createAccessToken(user));
    }

    // ------------------------------------------------------------------ status e reativar (B13)

    @Test
    void listaMostraOStatusDeCadaInstrutor() throws Exception {
        save("Carlos Instrutor", "carlos@gymapp.com", Role.INSTRUCTOR);
        User denise = User.invite("Denise Instrutora", new Email("denise@gymapp.com"), Role.INSTRUCTOR);
        denise.deactivate();
        userRepository.save(denise);

        mockMvc.perform(get("/api/instructors").cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].status").value(contains("PENDING", "INACTIVE")));
    }

    @Test
    void adminReativaInstrutor() throws Exception {
        User carlos = User.invite("Carlos Instrutor", new Email("carlos@gymapp.com"), Role.INSTRUCTOR);
        carlos.definePassword("{bcrypt}hash");
        carlos.deactivate();
        userRepository.save(carlos);

        mockMvc.perform(post("/api/instructors/{id}/reactivate", carlos.getId()).with(csrf()).cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isNoContent());

        entityManager.flush();
        entityManager.clear();
        assertThat(userRepository.findById(carlos.getId()).orElseThrow().getStatus()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void reativarQuemNaoEInstrutorVolta404() throws Exception {
        User ana = save("Ana Aluna", "ana@gymapp.com", Role.STUDENT);

        mockMvc.perform(post("/api/instructors/{id}/reactivate", ana.getId()).with(csrf()).cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INSTRUCTOR_NOT_FOUND"));
    }

    @Test
    void instrutorEAlunoNaoReativamInstrutor() throws Exception {
        User carlos = save("Carlos Instrutor", "carlos@gymapp.com", Role.INSTRUCTOR);

        for (Role role : new Role[] {Role.INSTRUCTOR, Role.STUDENT}) {
            mockMvc.perform(post("/api/instructors/{id}/reactivate", carlos.getId()).with(csrf()).cookie(cookieOf(role)))
                    .andExpect(status().isForbidden());
        }
    }
}
