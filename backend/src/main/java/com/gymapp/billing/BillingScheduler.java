package com.gymapp.billing;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Só o gatilho: diz QUANDO rodar. O que fazer está no BillingJob. */
// B19, passo 5: faltam as anotações e os métodos (veja o guia)
@Component
@ConditionalOnProperty("app.billing.scheduler.enabled")
public class BillingScheduler {

    private final BillingJob billingJob;

    public BillingScheduler(BillingJob billingJob) {
        this.billingJob = billingJob;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void runOnStartUp(){
        billingJob.run();
    }

    @Scheduled(cron = "${app.billing.scheduler.cron}", zone = "America/Sao_Paulo")
    public void runBillingJob(){
        billingJob.run();
    }
}
