package com.gymapp.billing;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;

@RestController
@RequestMapping("/api/billing")
@PreAuthorize("hasRole('ADMIN')")
public class BillingSummaryController {

    private final ChargeService chargeService;

    public BillingSummaryController(ChargeService chargeService) {
        this.chargeService = chargeService;
    }

    @GetMapping("/summary")
    public ResponseEntity<BillingSummaryResponse> summary(@RequestParam(required = false) YearMonth month){
        return ResponseEntity.ok(chargeService.summary(month));
    }
}
