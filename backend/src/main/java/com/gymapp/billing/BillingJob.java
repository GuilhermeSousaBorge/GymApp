package com.gymapp.billing;

import com.gymapp.memberships.ActiveMembership;
import com.gymapp.memberships.MembershipService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** A rotina diária: gera as mensalidades que faltam e marca as atrasadas. Rodar de novo não muda nada. */
@Component
public class BillingJob {

    private static final Logger log = LoggerFactory.getLogger(BillingJob.class);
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
        List<ActiveMembership> memberships = membershipService.listActive();
        LocalDate today = LocalDate.now(clock);
        for(ActiveMembership membership : memberships){
            try {
                chargeService.generateUntil(membership, today.plusDays(daysAhead));
            }catch (RuntimeException ex){
                log.error("Falha ao gerar as mensalidades da matrícula {}", membership.membershipId(), ex);
            }
        }
        chargeService.markOverdue(today);
    }
}
