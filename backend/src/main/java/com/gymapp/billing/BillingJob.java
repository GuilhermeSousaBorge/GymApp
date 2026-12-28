package com.gymapp.billing;

import com.gymapp.memberships.MembershipService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;

/** A rotina diária: gera as mensalidades que faltam e marca as atrasadas. Rodar de novo não muda nada. */
@Component
public class BillingJob {

    private final MembershipService membershipService;
    private final ChargeService chargeService;
    private final Clock clock;
    private final int daysAhead;

    public BillingJob(MembershipService membershipService,
                      ChargeService chargeService,
                      Clock clock,
                      @Value("${app.billing.days-ahead}") int daysAhead) {
        this.membershipService = membershipService;
        this.chargeService = chargeService;
        this.clock = clock;
        this.daysAhead = daysAhead;
    }

    public void run(){
        throw new UnsupportedOperationException("B19, passo 4");
    }
}
