package com.gymapp.memberships;

import com.gymapp.auth.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Sem id na URL: o aluno é quem está no token. */
@RestController
@RequestMapping("/api/me/membership")
@PreAuthorize("hasRole('STUDENT')")
public class MyMembershipController {

    private final MembershipService membershipService;

    public MyMembershipController(MembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @GetMapping
    public ResponseEntity<MembershipResponse> active(@AuthenticationPrincipal Jwt jwt){
        return ResponseEntity.ok(membershipService.activeOfUser(CurrentUser.from(jwt).id()));
    }
}
