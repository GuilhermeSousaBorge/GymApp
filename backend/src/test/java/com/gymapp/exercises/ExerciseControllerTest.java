package com.gymapp.exercises;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.TokenService;
import com.gymapp.auth.User;
import com.gymapp.shared.domain.Email;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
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
 * Exercícios: cadastro (ADMIN e INSTRUCTOR).
 *
 * POST /api/exercises                  { name, muscleGroup, equipment?, instructions?, videoUrl? } → 201 + Location
 * GET  /api/exercises/{id}             200 com ExerciseResponse
 * PUT  /api/exercises/{id}             mesmo corpo do POST → 200; opcional ausente limpa o campo
 * POST /api/exercises/{id}/deactivate  204, idempotente (e /activate)
 *
 * Erros: 400 VALIDATION_ERROR, INVALID_VIDEO_URL; 404 EXERCISE_NOT_FOUND; 409 EXERCISE_ALREADY_EXISTS.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class ExerciseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private ExerciseRepository exerciseRepository;

    @Autowired
    private EntityManager entityManager;

    /** A migração já traz um catálogo; aqui cada teste começa do zero. */
    @BeforeEach
    void startEmpty() {
        exerciseRepository.deleteAllInBatch();
    }

    @ParameterizedTest
    @EnumSource(names = {"ADMIN", "INSTRUCTOR"})
    void adminEInstrutorCriam(Role role) throws Exception {
        mockMvc.perform(send(post("/api/exercises"), role, """
                        { "name": "Supino Reto", "muscleGroup": "CHEST", "equipment": "Barra",
                          "instructions": "Desça até o peito", "videoUrl": "https://youtu.be/abc" }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Supino Reto"))
                .andExpect(jsonPath("$.muscleGroup").value("CHEST"))
                .andExpect(jsonPath("$.videoUrl").value("https://youtu.be/abc"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(header().string("Location", endsWith("/api/exercises/" + only().getId())));

        assertThat(exerciseRepository.count()).isEqualTo(1);
    }

    @Test
    void camposObrigatoriosVoltam400NoPostENoPut() throws Exception {
        UUID id = save("Supino").getId();

        for (MockHttpServletRequestBuilder request : new MockHttpServletRequestBuilder[] {
                post("/api/exercises"), put("/api/exercises/{id}", id)}) {
            mockMvc.perform(send(request, Role.ADMIN, "{ \"name\": \" \" }"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors[?(@.field == 'name')]").exists())
                    .andExpect(jsonPath("$.errors[?(@.field == 'muscleGroup')]").exists());
        }
    }

    @Test
    void videoSemHttpsVolta400() throws Exception {
        mockMvc.perform(send(post("/api/exercises"), Role.ADMIN, """
                        { "name": "Supino", "muscleGroup": "CHEST", "videoUrl": "javascript:alert(1)" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_VIDEO_URL"));
    }

    @Test
    void nomeRepetidoVolta409SemDiferenciarMaiusculas() throws Exception {
        save("Supino Reto");

        mockMvc.perform(send(post("/api/exercises"), Role.ADMIN, """
                        { "name": "supino reto", "muscleGroup": "CHEST" }
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EXERCISE_ALREADY_EXISTS"));
    }

    @Test
    void editarParaUmNomeRepetidoVolta409() throws Exception {
        save("Supino Reto");
        UUID id = save("Crucifixo").getId();

        mockMvc.perform(send(put("/api/exercises/{id}", id), Role.ADMIN, """
                        { "name": "Supino Reto", "muscleGroup": "CHEST" }
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EXERCISE_ALREADY_EXISTS"));
    }

    @Test
    void editaEConsulta() throws Exception {
        UUID id = save("Supino").getId();

        mockMvc.perform(send(put("/api/exercises/{id}", id), Role.INSTRUCTOR, """
                        { "name": "Remada", "muscleGroup": "BACK" }
                        """))
                .andExpect(status().isOk());
        entityManager.clear();

        mockMvc.perform(get("/api/exercises/{id}", id).cookie(cookieOf(Role.INSTRUCTOR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Remada"))
                .andExpect(jsonPath("$.muscleGroup").value("BACK"));
    }

    @Test
    void inexistenteVolta404EmTudo() throws Exception {
        UUID id = UUID.randomUUID();
        MockHttpServletRequestBuilder[] requests = {
                get("/api/exercises/{id}", id).cookie(cookieOf(Role.ADMIN)),
                send(put("/api/exercises/{id}", id), Role.ADMIN, "{ \"name\": \"X\", \"muscleGroup\": \"CORE\" }"),
                post("/api/exercises/{id}/deactivate", id).with(csrf()).cookie(cookieOf(Role.ADMIN)),
                post("/api/exercises/{id}/activate", id).with(csrf()).cookie(cookieOf(Role.ADMIN))
        };
        for (MockHttpServletRequestBuilder request : requests) {
            mockMvc.perform(request)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("EXERCISE_NOT_FOUND"));
        }
    }

    @Test
    void alunoNaoAcessa() throws Exception {
        UUID id = UUID.randomUUID();
        MockHttpServletRequestBuilder[] requests = {
                get("/api/exercises").cookie(cookieOf(Role.STUDENT)),
                get("/api/exercises/{id}", id).cookie(cookieOf(Role.STUDENT)),
                send(post("/api/exercises"), Role.STUDENT, "{ \"name\": \"X\", \"muscleGroup\": \"CORE\" }"),
                send(put("/api/exercises/{id}", id), Role.STUDENT, "{ \"name\": \"X\", \"muscleGroup\": \"CORE\" }"),
                post("/api/exercises/{id}/deactivate", id).with(csrf()).cookie(cookieOf(Role.STUDENT))
        };
        for (MockHttpServletRequestBuilder request : requests) {
            mockMvc.perform(request).andExpect(status().isForbidden());
        }
    }

    private Exercise save(String name) {
        return exerciseRepository.saveAndFlush(Exercise.create(name, MuscleGroup.CHEST, null, null, null));
    }

    private Exercise only() {
        return exerciseRepository.findAll().getFirst();
    }

    private MockHttpServletRequestBuilder send(MockHttpServletRequestBuilder request, Role role, String body) {
        return request.with(csrf()).cookie(cookieOf(role)).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private Cookie cookieOf(Role role) {
        User user = User.invite("Logado", new Email("logado-" + role.name().toLowerCase() + "@gymapp.com"), role);
        return new Cookie("access_token", tokenService.createAccessToken(user));
    }
}
