package com.gymapp.exercises;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.TestcontainersConfiguration;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * O catálogo que vem na migração, o que o banco recusa e o que o service grava sozinho.
 *
 * NÃO é @Transactional de propósito: a transação do teste esconderia um @Transactional esquecido no service.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class ExerciseCatalogTest {

    private static final String TEST_NAME = "Exercício do teste";

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private ExerciseRepository exerciseRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from exercises where name like ?", TEST_NAME + "%");
    }

    @Test
    void migracaoTrazOCatalogoInicial() {
        assertThat(exerciseRepository.findAll()).hasSize(29).allMatch(Exercise::isActive);
        // todo grupo muscular do enum tem pelo menos um exercício
        assertThat(exerciseRepository.findAll()).extracting(Exercise::getMuscleGroup).contains(MuscleGroup.values());
    }

    @Test
    void bancoRecusaGrupoELinkInvalidos() {
        assertThatThrownBy(() -> insert("LEGS", null)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert("CORE", "http://x.com")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void editarDesativarEAtivarFicamGravados() {
        UUID id = exerciseService.create(request(TEST_NAME)).id();

        exerciseService.edit(id, request(TEST_NAME + " 2"));
        assertThat(saved(id).getName()).isEqualTo(TEST_NAME + " 2");

        exerciseService.deactivate(id);
        assertThat(saved(id).isActive()).isFalse();

        exerciseService.activate(id);
        assertThat(saved(id).isActive()).isTrue();
    }

    private static ExerciseRequest request(String name) {
        return new ExerciseRequest(name, MuscleGroup.CORE, null, null, null);
    }

    private Exercise saved(UUID id) {
        return exerciseRepository.findById(id).orElseThrow();
    }

    private void insert(String muscleGroup, String videoUrl) {
        jdbcTemplate.update("insert into exercises (id, name, muscle_group, video_url) values (?, ?, ?, ?)",
                UUID.randomUUID(), TEST_NAME, muscleGroup, videoUrl);
    }
}
