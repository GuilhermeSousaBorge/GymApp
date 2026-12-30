package com.gymapp.exercises;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.TokenService;
import com.gymapp.auth.User;
import com.gymapp.shared.domain.Email;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.BeforeEach;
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
 * GET /api/exercises?q=&muscleGroup=&active= → PageResponse<ExerciseResponse>, por nome.
 *
 * Os três filtros são opcionais e se somam. q procura no nome, sem diferenciar maiúsculas.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class ExerciseListTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private ExerciseRepository exerciseRepository;

    @BeforeEach
    void setUp() {
        exerciseRepository.deleteAllInBatch();
        save("Supino Reto", MuscleGroup.CHEST, true);
        save("Supino Fechado", MuscleGroup.TRICEPS, true);
        save("Crucifixo", MuscleGroup.CHEST, true);
        save("Supino Antigo", MuscleGroup.CHEST, false);
    }

    @Test
    void semFiltroTrazTodosPorNome() throws Exception {
        list("")
                .andExpect(jsonPath("$.content[*].name")
                        .value(contains("Crucifixo", "Supino Antigo", "Supino Fechado", "Supino Reto")))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.size").value(20));
    }

    @Test
    void buscaPorParteDoNome() throws Exception {
        list("?q=SUPINO")
                .andExpect(jsonPath("$.content[*].name")
                        .value(contains("Supino Antigo", "Supino Fechado", "Supino Reto")));
    }

    @Test
    void filtraPorGrupoMuscular() throws Exception {
        list("?muscleGroup=TRICEPS").andExpect(jsonPath("$.content[*].name").value(contains("Supino Fechado")));
    }

    @Test
    void filtraPorAtivoEInativo() throws Exception {
        list("?active=true")
                .andExpect(jsonPath("$.content[*].name").value(contains("Crucifixo", "Supino Fechado", "Supino Reto")));
        list("?active=false").andExpect(jsonPath("$.content[*].name").value(contains("Supino Antigo")));
    }

    @Test
    void osFiltrosSeSomam() throws Exception {
        list("?q=supino&muscleGroup=CHEST&active=true")
                .andExpect(jsonPath("$.content[*].name").value(contains("Supino Reto")));
        list("?q=crucifixo&muscleGroup=TRICEPS").andExpect(jsonPath("$.content").value(empty()));
    }

    @Test
    void respeitaPageESizeEIgnoraSort() throws Exception {
        list("?page=1&size=3&sort=active,desc")
                .andExpect(jsonPath("$.content[*].name").value(contains("Supino Reto")))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void grupoQueNaoExisteVolta400() throws Exception {
        mockMvc.perform(get("/api/exercises?muscleGroup=PERNA").cookie(instructor())).andExpect(status().isBadRequest());
    }

    private ResultActions list(String query) throws Exception {
        return mockMvc.perform(get("/api/exercises" + query).cookie(instructor())).andExpect(status().isOk());
    }

    private void save(String name, MuscleGroup muscleGroup, boolean active) {
        Exercise exercise = Exercise.create(name, muscleGroup, null, null, null);
        if (!active) exercise.deactivate();
        exerciseRepository.save(exercise);
    }

    private Cookie instructor() {
        User user = User.invite("Logado", new Email("logado@gymapp.com"), Role.INSTRUCTOR);
        return new Cookie("access_token", tokenService.createAccessToken(user));
    }
}
