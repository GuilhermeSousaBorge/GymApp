package com.gymapp.billing;

/** PENDING ainda vai vencer ou vence hoje; OVERDUE passou do vencimento sem pagamento. */
public enum ChargeStatus {
    PENDING,
    OVERDUE,
    PAID,
    CANCELLED
}
