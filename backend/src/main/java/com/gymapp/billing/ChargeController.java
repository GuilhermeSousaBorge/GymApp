package com.gymapp.billing;

import com.gymapp.auth.CurrentUser;
import com.gymapp.shared.api.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.UUID;

@RequestMapping("/api/charges")
@RestController
@PreAuthorize("hasRole('ADMIN')")
public class ChargeController {

    private final ChargeService chargeService;

    public ChargeController(ChargeService chargeService) {
        this.chargeService = chargeService;
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<Void> pay(@PathVariable UUID id, @Valid @RequestBody PayChargeRequest chargeRequest, @AuthenticationPrincipal Jwt jwt){
        chargeService.pay(id, chargeRequest, CurrentUser.from(jwt).id());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Void> cancel(@PathVariable UUID id, @Valid @RequestBody ChargeReasonRequest chargeRequest, @AuthenticationPrincipal Jwt jwt){
        chargeService.cancel(id, chargeRequest, CurrentUser.from(jwt).id());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reopen")
    public ResponseEntity<Void> reopen(@PathVariable UUID id, @Valid @RequestBody ChargeReasonRequest chargeRequest, @AuthenticationPrincipal Jwt jwt){
        chargeService.reopen(id, chargeRequest, CurrentUser.from(jwt).id());
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<PageResponse<ChargeSummaryResponse>> list(
            @RequestParam(required = false) ChargeStatus status,
            @RequestParam(required = false) YearMonth month,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20) Pageable pageable
    ){
        return ResponseEntity.ok(chargeService.list(status, month, q, pageable));
    }
}
