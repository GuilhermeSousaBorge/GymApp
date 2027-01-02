package com.gymapp.training;

import com.gymapp.auth.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Sem id na URL: o aluno é quem está no token, então ele não cria ficha para outra pessoa. */
@RestController
@PreAuthorize("hasRole('STUDENT')")
public class MyProgramController {

    private final ProgramService programService;

    public MyProgramController(ProgramService programService) {
        this.programService = programService;
    }

    @PostMapping("/api/me/programs")
    public ResponseEntity<ProgramResponse> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProgramRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(programService.createOwn(CurrentUser.from(jwt).id(), request));
    }
}
