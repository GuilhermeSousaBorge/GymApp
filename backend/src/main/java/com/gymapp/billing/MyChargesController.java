package com.gymapp.billing;

import com.gymapp.auth.CurrentUser;
import com.gymapp.shared.api.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Sem id na URL: o aluno é quem está no token. */
@RestController
@RequestMapping("/api/me/charges")
@PreAuthorize("hasRole('STUDENT')")
public class MyChargesController {

    private final ChargeService chargeService;

    public MyChargesController(ChargeService chargeService) {
        this.chargeService = chargeService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<ChargeResponse>> list(@AuthenticationPrincipal Jwt jwt, @PageableDefault(size = 20) Pageable pageable){
        return ResponseEntity.ok(chargeService.listOfUser(CurrentUser.from(jwt).id(), pageable));
    }
}
