package com.gymapp.exercises;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.TokenService;
import com.gymapp.auth.User;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.error.ConflictException;
import com.gymapp.shared.error.NotFoundException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.servlet.http.Cookie;

import java.util.Set;
import java.util.UUID;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * B22, passo 3: o que o catálogo oferece para quem monta uma ficha.
 *
 *   requireActive(ids)            todos existem e estão ativos; senão, 404 ou 409, numa consulta só
 *   GET /api/exercises (STUDENT)  só os ativos, mesmo pedindo ?active=false
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class ExerciseForProgramTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private ExerciseRepository exerciseRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private Exercise supino;
    private Exercise prancha;
    private Exercise antigo;

    @BeforeEach
    void setUp() {
        exerciseRepository.deleteAllInBatch();
        supino = save("Supino Reto", true);
        prancha = save("Prancha", true);
        antigo = save("Aparelho Antigo", false);
        entityManager.flush();
        entityManager.clear();
    }

    @Nested
    class RequireActive {

        @Test
        void todosAtivosPassa() {
            assertThatCode(() -> exerciseService.requireActive(Set.of(supino.getId(), prancha.getId())))
                    .doesNotThrowAnyException();
        }

        @Test
        void umQueNaoExisteVolta404() {
            assertThatThrownBy(() -> exerciseService.requireActive(Set.of(supino.getId(), UUID.randomUUID())))
                    .isInstanceOf(NotFoundException.class)
                    .hasFieldOrPropertyWithValue("code", "EXERCISE_NOT_FOUND");
        }

        @Test
        void umDesativadoVolta409ComONomeDele() {
            assertThatThrownBy(() -> exerciseService.requireActive(Set.of(supino.getId(), antigo.getId())))
                    .isInstanceOf(ConflictException.class)
                    .hasFieldOrPropertyWithValue("code", "EXERCISE_INACTIVE")
                    .hasMessageContaining("Aparelho Antigo");
        }

        /** Uma ficha pode ter 140 exercícios: buscar um por um seriam 140 idas ao banco. */
        @Test
        void fazUmaConsultaSo() {
            Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
            boolean before = statistics.isStatisticsEnabled();
            statistics.setStatisticsEnabled(true);
            statistics.clear();
            try {
                exerciseService.requireActive(Set.of(supino.getId(), prancha.getId()));
                assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
            } finally {
                statistics.setStatisticsEnabled(before);
            }
        }
    }

    @Nested
    class ListaDoAluno {

        @Test
        void alunoSoVeOsAtivos() throws Exception {
            list(Role.STUDENT, "").andExpect(jsonPath("$.content[*].name").value(contains("Prancha", "Supino Reto")));
        }

        @Test
        void pedirOsInativosNaoMudaNada() throws Exception {
            list(Role.STUDENT, "?active=false")
                    .andExpect(jsonPath("$.content[*].name").value(contains("Prancha", "Supino Reto")));
        }

        @Test
        void osOutrosFiltrosContinuamValendo() throws Exception {
            list(Role.STUDENT, "?q=supino").andExpect(jsonPath("$.content[*].name").value(contains("Supino Reto")));
        }

        @Test
        void aEquipeContinuaVendoOsInativos() throws Exception {
            list(Role.INSTRUCTOR, "?active=false")
                    .andExpect(jsonPath("$.content[*].name").value(contains("Aparelho Antigo")));
            list(Role.ADMIN, "").andExpect(jsonPath("$.totalElements").value(3));
        }
    }

    // ------------------------------------------------------------------ apoio

    private Exercise save(String name, boolean active) {
        Exercise exercise = Exercise.create(name, MuscleGroup.CHEST, null, null, null);
        if (!active) exercise.deactivate();
        return exerciseRepository.save(exercise);
    }

    private ResultActions list(Role role, String query) throws Exception {
        User user = User.invite("Logado", new Email("logado@gymapp.com"), role);
        Cookie cookie = new Cookie("access_token", tokenService.createAccessToken(user));
        return mockMvc.perform(get("/api/exercises" + query).cookie(cookie)).andExpect(status().isOk());
    }
}
