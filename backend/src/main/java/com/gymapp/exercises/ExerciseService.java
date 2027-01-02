package com.gymapp.exercises;

import com.gymapp.auth.CurrentUser;
import com.gymapp.shared.api.PageResponse;
import com.gymapp.shared.error.ConflictException;
import com.gymapp.shared.error.NotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
public class ExerciseService {

    private final ExerciseRepository exerciseRepository;

    public ExerciseService(ExerciseRepository exerciseRepository) {
        this.exerciseRepository = exerciseRepository;
    }

    @Transactional
    public ExerciseResponse create(ExerciseRequest request) {
        Exercise exercise = Exercise.create(request.name(), request.muscleGroup(), request.equipment(),
                request.instructions(), request.videoUrl());
        return save(exercise);
    }

    @Transactional(readOnly = true)
    public ExerciseResponse get(UUID id) {
        return ExerciseResponse.from(find(id));
    }

    @Transactional
    public ExerciseResponse edit(UUID id, ExerciseRequest request) {
        Exercise exercise = find(id);
        exercise.update(request.name(), request.muscleGroup(), request.equipment(),
                request.instructions(), request.videoUrl());
        return save(exercise);
    }

    @Transactional
    public void deactivate(UUID id) {
        find(id).deactivate();
    }

    @Transactional
    public void activate(UUID id) {
        find(id).activate();
    }

    /** Para o módulo training: todos os ids existem e estão ativos, ou a ficha não pode ser gravada. */
    @Transactional(readOnly = true)
    public void requireActive(Set<UUID> ids) {
        throw new UnsupportedOperationException("B22, passo 3");
    }

    /** Os três filtros são opcionais: nulo quer dizer "sem filtro". O aluno só vê os ativos, peça o que pedir. */
    @Transactional(readOnly = true)
    public PageResponse<ExerciseResponse> list(CurrentUser viewer, String q, MuscleGroup muscleGroup, Boolean active, Pageable pageable) {

       Page<Exercise> exercises = exerciseRepository.search(
               muscleGroup,
               active, // B22, passo 3: o aluno só pode ver os ativos
               q == null ? "" : q,
               PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
       return PageResponse.from(exercises.map(ExerciseResponse::from));
    }

    /** O flush manda o SQL agora, para o índice único do nome responder aqui dentro e virar 409. */
    private ExerciseResponse save(Exercise exercise) {
        try {
            return ExerciseResponse.from(exerciseRepository.saveAndFlush(exercise));
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Já existe um exercício com esse nome", "EXERCISE_ALREADY_EXISTS");
        }
    }

    private Exercise find(UUID id) {
        return exerciseRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Exercício não encontrado", "EXERCISE_NOT_FOUND"));
    }
}
