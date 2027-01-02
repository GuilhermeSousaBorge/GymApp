package com.gymapp.training;

import com.gymapp.auth.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
public class ProgramController {

    private final ProgramService programService;

    public ProgramController(ProgramService programService) {
        this.programService = programService;
    }

    // fica aqui, e não no StudentController: people não pode conhecer training
    @PostMapping("/api/students/{studentId}/programs")
    public ResponseEntity<ProgramResponse> create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID studentId,
                                                  @Valid @RequestBody ProgramRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(programService.createFor(studentId, CurrentUser.from(jwt), request));
    }
}
