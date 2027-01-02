package com.gymapp.exercises;

import com.gymapp.auth.CurrentUser;
import com.gymapp.shared.api.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

/** O catálogo é da equipe. O aluno só consulta a lista, para montar a própria ficha. */
@RestController
@RequestMapping("/api/exercises")
@PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
public class ExerciseController {

    private final ExerciseService exerciseService;

    public ExerciseController(ExerciseService exerciseService) {
        this.exerciseService = exerciseService;
    }

    @PostMapping
    public ResponseEntity<ExerciseResponse> create(@Valid @RequestBody ExerciseRequest request) {
        ExerciseResponse response = exerciseService.create(request);
        return ResponseEntity.created(URI.create("/api/exercises/" + response.id())).body(response);
    }

    // a regra do método vale no lugar da regra da classe, só para esta rota
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR', 'STUDENT')")
    public ResponseEntity<PageResponse<ExerciseResponse>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) MuscleGroup muscleGroup,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(exerciseService.list(CurrentUser.from(jwt), q, muscleGroup, active, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExerciseResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(exerciseService.get(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ExerciseResponse> edit(@PathVariable UUID id, @Valid @RequestBody ExerciseRequest request) {
        return ResponseEntity.ok(exerciseService.edit(id, request));
    }

    @PostMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        exerciseService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<Void> activate(@PathVariable UUID id) {
        exerciseService.activate(id);
        return ResponseEntity.noContent().build();
    }
}
