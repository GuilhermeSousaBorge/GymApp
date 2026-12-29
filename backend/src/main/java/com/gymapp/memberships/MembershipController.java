package com.gymapp.memberships;

import com.gymapp.auth.CurrentUser;
import com.gymapp.shared.api.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@PreAuthorize("hasRole('ADMIN')")
public class MembershipController {

    private final MembershipService membershipService;

    public MembershipController(MembershipService membershipService) {
        this.membershipService = membershipService;
    }

    // sem Location: não existe GET de uma matrícula só, ela aparece no histórico do aluno
    @PostMapping("/api/memberships")
    public ResponseEntity<MembershipResponse> enroll(@Valid @RequestBody CreateMembershipRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(membershipService.enroll(request));
    }

    @GetMapping("/api/memberships")
    public ResponseEntity<PageResponse<MembershipSummaryResponse>> list(
            @RequestParam(required = false) MembershipStatus status,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20) Pageable pageable){
        return ResponseEntity.ok(membershipService.list(status, q, pageable));
    }

    // fica aqui, e não no StudentController: people não pode conhecer memberships
    @GetMapping("/api/students/{studentId}/memberships")
    public ResponseEntity<PageResponse<MembershipResponse>> history(@PathVariable UUID studentId, @PageableDefault(size = 20) Pageable pageable){
        return ResponseEntity.ok(membershipService.history(studentId, pageable));
    }

    @PostMapping("/api/memberships/{id}/cancel")
    public ResponseEntity<Void> cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody CancelMembershipRequest request){
        membershipService.cancel(id, request.reason(), CurrentUser.from(jwt).id());
        return ResponseEntity.noContent().build();
    }
}
