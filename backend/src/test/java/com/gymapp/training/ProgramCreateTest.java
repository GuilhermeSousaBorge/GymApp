package com.gymapp.training;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.TokenService;
import com.gymapp.auth.User;
import com.gymapp.auth.UserRepository;
import com.gymapp.exercises.Exercise;
import com.gymapp.exercises.ExerciseRepository;
import com.gymapp.exercises.MuscleGroup;
import com.gymapp.people.Student;
import com.gymapp.people.StudentRepository;
import com.gymapp.shared.domain.Cpf;
import com.gymapp.shared.domain.Email;

import jakarta.servlet.http.Cookie;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * B22, passo 4: gravar a ficha inteira.
 *
 *   POST /api/students/{id}/programs   ADMIN e o instrutor responsável
 *   POST /api/me/programs              o próprio aluno
 *
 * Criar arquiva a ficha que estava ativa, seja de quem for.
 * Erros: 404 STUDENT_NOT_FOUND, EXERCISE_NOT_FOUND; 409 STUDENT_INACTIVE, EXERCISE_INACTIVE, CONCURRENT_UPDATE;
 * 400 VALIDATION_ERROR, INVALID_WORKOUT_COUNT, INVALID_EXERCISE_COUNT.
 *
 * NÃO é @Transactional: assim o teste percebe um @Transactional esquecido no service. Por isso limpa no fim.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class ProgramCreateTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private ExerciseRepository exerciseRepository;

    @Autowired
    private ProgramRepository programRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transaction;

    private User admin;
    private User carlos;
    private User outroInstrutor;
    private User maria;
    private Student student;
    private Exercise supino;
    private Exercise agachamento;
    private Exercise desativado;

    @BeforeEach
    void setUp() {
        admin = user("Recepção", "recepcao@gymapp.com", Role.ADMIN);
        carlos = user("Carlos", "carlos@gymapp.com", Role.INSTRUCTOR);
        outroInstrutor = user("Paula", "paula@gymapp.com", Role.INSTRUCTOR);
        maria = user("Maria", "maria@gymapp.com", Role.STUDENT);
        student = Student.register(maria.getId(), new Cpf("529.982.247-25"), null, null, null);
        student.assignInstructor(carlos.getId());
        student = studentRepository.save(student);
        supino = exercise("Supino do teste", true);
        agachamento = exercise("Agachamento do teste", true);
        desativado = exercise("Aparelho quebrado do teste", false);
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from programs");
        exerciseRepository.deleteById(supino.getId());
        exerciseRepository.deleteById(agachamento.getId());
        exerciseRepository.deleteById(desativado.getId());
        studentRepository.deleteById(student.getId());
        for (User user : new User[]{admin, carlos, outroInstrutor, maria}) userRepository.deleteById(user.getId());
    }

    // ------------------------------------------------------------------ criar

    @Test
    void oInstrutorGravaAFichaInteira() throws Exception {
        create(carlos, """
                { "name": "Hipertrofia", "goal": "Ganhar massa", "workouts": [
                    { "name": "Treino A", "notes": "Aquecer", "exercises": [
                        { "exerciseId": "%1$s", "sets": 4, "reps": "8-12", "restSeconds": 90, "notes": "Devagar" },
                        { "exerciseId": "%2$s", "sets": 3, "reps": "até a falha" } ] },
                    { "name": "Treino B", "exercises": [ { "exerciseId": "%2$s", "sets": 5, "reps": "5" } ] } ] }
                """.formatted(supino.getId(), agachamento.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(student.getId().toString()))
                .andExpect(jsonPath("$.createdBy").value(carlos.getId().toString()))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.workouts[*].name").value(contains("Treino A", "Treino B")))
                .andExpect(jsonPath("$.workouts[0].exercises[*].exerciseId")
                        .value(contains(supino.getId().toString(), agachamento.getId().toString())))
                .andExpect(jsonPath("$.workouts[0].exercises[0].restSeconds").value(90))
                .andExpect(jsonPath("$.workouts[0].exercises[1].reps").value("até a falha"));

        // só o Program foi salvo, e o cascade levou os filhos
        assertThat(count("programs")).isEqualTo(1);
        assertThat(count("workouts")).isEqualTo(2);
        assertThat(count("workout_exercises")).isEqualTo(3);
    }

    @Test
    void oAdminCriaParaQualquerAluno() throws Exception {
        create(admin, body("Ficha")).andExpect(status().isCreated());
    }

    @Test
    void oAlunoCriaAPropriaFicha() throws Exception {
        perform(post("/api/me/programs"), maria, body("Minha ficha"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(student.getId().toString()))
                // created_by é o usuário, e não o aluno: são ids diferentes
                .andExpect(jsonPath("$.createdBy").value(maria.getId().toString()));
    }

    // ------------------------------------------------------------------ trocar a ficha ativa

    @Test
    void aSegundaFichaArquivaAPrimeira() throws Exception {
        create(carlos, body("Primeira")).andExpect(status().isCreated());
        create(carlos, body("Segunda")).andExpect(status().isCreated());

        assertThat(statusOf("Primeira")).isEqualTo("ARCHIVED");
        assertThat(statusOf("Segunda")).isEqualTo("ACTIVE");
    }

    @Test
    void aFichaDoAlunoArquivaADoInstrutor() throws Exception {
        create(carlos, body("Do instrutor")).andExpect(status().isCreated());
        perform(post("/api/me/programs"), maria, body("Da Maria")).andExpect(status().isCreated());

        assertThat(statusOf("Do instrutor")).isEqualTo("ARCHIVED");
        assertThat(statusOf("Da Maria")).isEqualTo("ACTIVE");
    }

    @Test
    void seANovaFalharAPrimeiraContinuaAtiva() throws Exception {
        create(carlos, body("Primeira")).andExpect(status().isCreated());
        create(carlos, body("Segunda", desativado.getId())).andExpect(status().isConflict());
        create(carlos, "{ \"name\": \"Terceira\", \"workouts\": [] }").andExpect(status().isBadRequest());

        assertThat(statusOf("Primeira")).isEqualTo("ACTIVE");
        assertThat(count("programs")).isEqualTo(1);
    }

    /** Dois cliques em "Salvar": nenhum dos dois vê ficha ativa, e o índice único barra o segundo. */
    @Test
    void duasFichasAoMesmoTempoVolta409() throws Exception {
        CompletableFuture<MockHttpServletResponse> second = transaction.execute(tx -> {
            jdbcTemplate.update("insert into programs (id, student_id, created_by, name, status) values (?, ?, ?, 'Primeira', 'ACTIVE')",
                    UUID.randomUUID(), student.getId(), carlos.getId());
            CompletableFuture<MockHttpServletResponse> other = CompletableFuture.supplyAsync(() -> {
                try {
                    return create(carlos, body("Segunda")).andReturn().getResponse();
                } catch (Exception ex) {
                    throw new IllegalStateException(ex);
                }
            });
            waitUntilBlockedOrDone(other);
            return other;
        });

        MockHttpServletResponse response = second.get(10, TimeUnit.SECONDS);
        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(response.getContentAsString()).contains("CONCURRENT_UPDATE");
    }

    // ------------------------------------------------------------------ recusas

    @Test
    void alunoDeOutroInstrutorVolta404() throws Exception {
        create(outroInstrutor, body("Ficha"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
    }

    @Test
    void alunoInativoVolta409NasDuasRotas() throws Exception {
        jdbcTemplate.update("update users set status = 'INACTIVE' where id = ?", maria.getId());

        create(carlos, body("Ficha"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STUDENT_INACTIVE"));
        // o token dele ainda vale por alguns minutos depois de desativado
        perform(post("/api/me/programs"), maria, body("Ficha")).andExpect(status().isConflict());
    }

    @Test
    void exercicioDesativadoVolta409EInexistente404() throws Exception {
        create(carlos, body("Ficha", desativado.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EXERCISE_INACTIVE"));
        create(carlos, body("Ficha", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EXERCISE_NOT_FOUND"));
    }

    @Test
    void semTreinoOuSemExercicioVolta400() throws Exception {
        create(carlos, "{ \"name\": \"Ficha\", \"workouts\": [] }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_WORKOUT_COUNT"));
        create(carlos, "{ \"name\": \"Ficha\", \"workouts\": [ { \"name\": \"Treino A\", \"exercises\": [] } ] }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_EXERCISE_COUNT"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{ \"name\": \" \", \"workouts\": [] }",
            "{ \"name\": \"Ficha\" }",
            "{ \"name\": \"Ficha\", \"workouts\": [ null ] }",
            "{ \"name\": \"Ficha\", \"workouts\": [ { \"name\": \"\", \"exercises\": [] } ] }",
            "{ \"name\": \"Ficha\", \"workouts\": [ { \"name\": \"A\", \"exercises\": [ { \"sets\": 0, \"reps\": \"10\" } ] } ] }"
    })
    void corpoInvalidoVolta400(String body) throws Exception {
        create(carlos, body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void cadaPapelSoUsaARotaDele() throws Exception {
        create(maria, body("Ficha")).andExpect(status().isForbidden());
        perform(post("/api/me/programs"), carlos, body("Ficha")).andExpect(status().isForbidden());
        perform(post("/api/me/programs"), admin, body("Ficha")).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ apoio

    private ResultActions create(User actor, String body) throws Exception {
        return perform(post("/api/students/{id}/programs", student.getId()), actor, body);
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, User actor, String body) throws Exception {
        return mockMvc.perform(request.with(csrf())
                .cookie(new Cookie("access_token", tokenService.createAccessToken(actor)))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String body(String name) {
        return body(name, supino.getId());
    }

    private String body(String name, UUID exerciseId) {
        return """
                { "name": "%s", "workouts": [
                    { "name": "Treino A", "exercises": [ { "exerciseId": "%s", "sets": 3, "reps": "10" } ] } ] }
                """.formatted(name, exerciseId);
    }

    private String statusOf(String name) {
        return jdbcTemplate.queryForObject("select status from programs where name = ?", String.class, name);
    }

    private Integer count(String table) {
        return jdbcTemplate.queryForObject("select count(*) from " + table, Integer.class);
    }

    private User user(String name, String email, Role role) {
        return userRepository.save(User.invite(name, new Email(email), role));
    }

    private Exercise exercise(String name, boolean active) {
        Exercise exercise = Exercise.create(name, MuscleGroup.CHEST, null, null, null);
        if (!active) exercise.deactivate();
        return exerciseRepository.save(exercise);
    }

    private void waitUntilBlockedOrDone(CompletableFuture<?> other) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (!other.isDone() && System.nanoTime() < deadline) {
            Integer blocked = jdbcTemplate.queryForObject("select count(*) from pg_locks where not granted", Integer.class);
            if (blocked != null && blocked > 0) return;
            Thread.onSpinWait();
        }
    }
}
