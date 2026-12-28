package com.gymapp.billing;

/** Só o gatilho: diz QUANDO rodar. O que fazer está no BillingJob. */
// B19, passo 5: faltam as anotações e os métodos (veja o guia)
public class BillingScheduler {

    private final BillingJob billingJob;

    public BillingScheduler(BillingJob billingJob) {
        this.billingJob = billingJob;
    }
}
