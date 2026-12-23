package com.gymapp.people;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * B11 parte 3: editar, atribuir instrutor e desativar (tudo só ADMIN).
 *
 * PUT /api/students/{id}
 *   corpo: { name, birthDate?, phone?, healthNotes? }   (e-mail e CPF não mudam aqui)
 *   - o nome mora no User: muda pelo UserService (fronteira da parte 1)
 *   - campo opcional ausente/nulo LIMPA o valor (PUT troca o recurso inteiro)
 *   - 200 com StudentResponse; 400 VALIDATION_ERROR sem nome; 404 STUDENT_NOT_FOUND
 *
 * PUT /api/students/{id}/instructor
 *   corpo: { instructorId }   (null desliga o aluno do instrutor)
 *   - instructorId tem que ser de um usuário INSTRUCTOR que não esteja INACTIVE,
 *     senão 400 INVALID_INSTRUCTOR (inclusive id que não existe)
 *   - 200 com StudentResponse
 *
 * POST /api/students/{id}/deactivate
 *   - desativa o User do aluno (status INACTIVE): ele não consegue mais entrar (B7 já barra inativo)
 *   - 204 No Content; chamar de novo continua 204 (idempotente)
 *
 * INSTRUCTOR e STUDENT: 403 em todos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class StudentUpdateTest {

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

    // ------------------------------------------------------------------ editar

    @Test
    void adminEditaAluno() throws Exception {
        mockMvc.perform(asAdmin(put("/api/students/{id}", mariaId), """
                        { "name": "Maria O. Santos", "birthDate": "1996-04-11", "phone": "11911112222", "healthNotes": "Sem restrições" }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Maria O. Santos"))
                .andExpect(jsonPath("$.birthDate").value("1996-04-11"))
                .andExpect(jsonPath("$.phone").value("11911112222"))
                .andExpect(jsonPath("$.healthNotes").value("Sem restrições"))
                .andExpect(jsonPath("$.email").value("maria@gymapp.com"))
                .andExpect(jsonPath("$.cpf").value("529.982.247-25"));

        // e ficou gravado (o nome no users)
        refresh();
        mockMvc.perform(get("/api/students/{id}", mariaId).cookie(cookieOf(Role.ADMIN)))
                .andExpect(jsonPath("$.name").value("Maria O. Santos"))
                .andExpect(jsonPath("$.phone").value("11911112222"));
    }

    @Test
    void campoOpcionalAusenteLimpaOValor() throws Exception {
        mockMvc.perform(asAdmin(put("/api/students/{id}", mariaId), """
                        { "name": "Maria Oliveira" }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.birthDate").doesNotExist())
                .andExpect(jsonPath("$.phone").doesNotExist())
                .andExpect(jsonPath("$.healthNotes").doesNotExist());
    }

    @Test
    void editarSemNomeVolta400() throws Exception {
        mockMvc.perform(asAdmin(put("/api/students/{id}", mariaId), """
                        { "name": "  ", "phone": "11911112222" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')]").exists());
    }

    @Test
    void editarComNascimentoNoFuturoVolta400() throws Exception {
        mockMvc.perform(asAdmin(put("/api/students/{id}", mariaId), """
                        { "name": "Maria Oliveira", "birthDate": "2999-01-01" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_BIRTH_DATE"));
    }

    @Test
    void editarAlunoInexistenteVolta404() throws Exception {
        mockMvc.perform(asAdmin(put("/api/students/{id}", UUID.randomUUID()), """
                        { "name": "Fulano de Tal" }
                        """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
    }

    // ------------------------------------------------------------------ atribuir instrutor

    @Test
    void adminAtribuiInstrutor() throws Exception {
        User carlos = userRepository.save(User.invite("Carlos Instrutor", new Email("carlos@gymapp.com"), Role.INSTRUCTOR));

        mockMvc.perform(asAdmin(put("/api/students/{id}/instructor", mariaId), """
                        { "instructorId": "%s" }
                        """.formatted(carlos.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instructorId").value(carlos.getId().toString()))
                // o resto da ficha continua sendo da aluna, não do instrutor
                .andExpect(jsonPath("$.name").value("Maria Oliveira"))
                .andExpect(jsonPath("$.email").value("maria@gymapp.com"));

        // agora o Carlos enxerga a Maria (escopo da parte 2)
        refresh();
        mockMvc.perform(get("/api/students/{id}", mariaId).cookie(cookieOf(carlos)))
                .andExpect(status().isOk());
    }

    @Test
    void instructorIdNuloDesligaDoInstrutor() throws Exception {
        User carlos = userRepository.save(User.invite("Carlos Instrutor", new Email("carlos@gymapp.com"), Role.INSTRUCTOR));
        mockMvc.perform(asAdmin(put("/api/students/{id}/instructor", mariaId),
                "{ \"instructorId\": \"%s\" }".formatted(carlos.getId()))).andExpect(status().isOk());

        mockMvc.perform(asAdmin(put("/api/students/{id}/instructor", mariaId), """
                        { "instructorId": null }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instructorId").doesNotExist());
    }

    @Test
    void naoAtribuiUsuarioQueNaoEInstrutor() throws Exception {
        User outroAluno = userRepository.save(User.invite("Outro Aluno", new Email("outro@gymapp.com"), Role.STUDENT));

        mockMvc.perform(asAdmin(put("/api/students/{id}/instructor", mariaId),
                        "{ \"instructorId\": \"%s\" }".formatted(outroAluno.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INSTRUCTOR"));
    }

    @Test
    void naoAtribuiInstrutorInativo() throws Exception {
        User inativo = User.invite("Instrutor Antigo", new Email("antigo@gymapp.com"), Role.INSTRUCTOR);
        inativo.deactivate();
        userRepository.save(inativo);

        mockMvc.perform(asAdmin(put("/api/students/{id}/instructor", mariaId),
                        "{ \"instructorId\": \"%s\" }".formatted(inativo.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INSTRUCTOR"));
    }

    @Test
    void naoAtribuiIdQueNaoExiste() throws Exception {
        mockMvc.perform(asAdmin(put("/api/students/{id}/instructor", mariaId),
                        "{ \"instructorId\": \"%s\" }".formatted(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INSTRUCTOR"));
    }

    // ------------------------------------------------------------------ desativar

    @Test
    void adminDesativaAluno() throws Exception {
        mockMvc.perform(post("/api/students/{id}/deactivate", mariaId).with(csrf()).cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isNoContent());

        refresh();
        User maria = userRepository.findByEmail(new Email("maria@gymapp.com")).orElseThrow();
        assertThat(maria.getStatus()).isEqualTo(UserStatus.INACTIVE);
    }

    @Test
    void desativarDuasVezesContinua204() throws Exception {
        mockMvc.perform(post("/api/students/{id}/deactivate", mariaId).with(csrf()).cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/students/{id}/deactivate", mariaId).with(csrf()).cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isNoContent());
    }

    @Test
    void desativarAlunoInexistenteVolta404() throws Exception {
        mockMvc.perform(post("/api/students/{id}/deactivate", UUID.randomUUID()).with(csrf()).cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
    }

    // ------------------------------------------------------------------ quem não pode

    @Test
    void instrutorNaoEditaNemAtribuiNemDesativa() throws Exception {
        Cookie instructor = cookieOf(Role.INSTRUCTOR);

        mockMvc.perform(put("/api/students/{id}", mariaId).with(csrf()).cookie(instructor)
                        .contentType(MediaType.APPLICATION_JSON).content("{ \"name\": \"Hack\" }"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/students/{id}/instructor", mariaId).with(csrf()).cookie(instructor)
                        .contentType(MediaType.APPLICATION_JSON).content("{ \"instructorId\": null }"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/students/{id}/deactivate", mariaId).with(csrf()).cookie(instructor))
                .andExpect(status().isForbidden());
    }

    @Test
    void alunoNaoEdita() throws Exception {
        mockMvc.perform(put("/api/students/{id}", mariaId).with(csrf()).cookie(cookieOf(Role.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON).content("{ \"name\": \"Hack\" }"))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ apoio

    private MockHttpServletRequestBuilder asAdmin(MockHttpServletRequestBuilder request, String body) {
        return request.with(csrf()).cookie(cookieOf(Role.ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content(body);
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
