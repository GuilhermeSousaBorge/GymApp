package com.gymapp.training;

import com.gymapp.auth.CurrentUser;
import com.gymapp.exercises.ExerciseService;
import com.gymapp.people.StudentResponse;
import com.gymapp.people.StudentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ProgramService {

    private final ProgramRepository programRepository;
    private final StudentService studentService;
    private final ExerciseService exerciseService;

    public ProgramService(ProgramRepository programRepository, StudentService studentService, ExerciseService exerciseService) {
        this.programRepository = programRepository;
        this.studentService = studentService;
        this.exerciseService = exerciseService;
    }

    /** A equipe monta a ficha de um aluno. O instrutor só alcança os alunos dele. */
    @Transactional
    public ProgramResponse createFor(UUID studentId, CurrentUser actor, ProgramRequest request) {
        return create(studentService.get(studentId, actor), actor.id(), request);
    }

    /** O aluno monta a própria ficha. userId é o id do usuário (do token), e não o do aluno. */
    @Transactional
    public ProgramResponse createOwn(UUID userId, ProgramRequest request) {
        return create(studentService.findByUser(userId), userId, request);
    }

    /** As duas rotas terminam aqui. createdBy é o id do usuário que está montando a ficha. */
    private ProgramResponse create(StudentResponse student, UUID createdBy, ProgramRequest request) {
        throw new UnsupportedOperationException("B22, passo 4");
    }
}
