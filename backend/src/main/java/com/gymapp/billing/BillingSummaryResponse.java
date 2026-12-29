package com.gymapp.billing;

/**
 * O dinheiro de um mês, em centavos.
 *
 * @param month         o mês do resumo, como 2027-01
 * @param receivedCents o que foi pago no mês (pela data do pagamento)
 * @param pendingCents  o que ainda está pendente e vence no mês
 * @param overdueCents  tudo o que está atrasado, de qualquer mês
 */
public record BillingSummaryResponse(String month, long receivedCents, long pendingCents, long overdueCents) {
}
