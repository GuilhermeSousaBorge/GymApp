package com.gymapp.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.shared.domain.Money;
import com.gymapp.shared.error.ConflictException;
import com.gymapp.shared.error.InvalidDataException;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * B18, passo 1: dar baixa e desfazer, dentro da entidade. Sem banco e sem Spring.
 *
 *   PENDING, OVERDUE --pay-->    PAID
 *   PAID             --reopen--> PENDING (vence hoje ou depois) ou OVERDUE (já venceu)
 */
class ChargePaymentTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 9);

    @ParameterizedTest
    @EnumSource(names = {"PENDING", "OVERDUE"})
    void daBaixaNaQueEstaEmAberto(ChargeStatus status) {
        Charge charge = chargeWith(status, TODAY);

        charge.pay(PaymentMethod.PIX, TODAY.minusDays(1), TODAY);

        assertThat(charge.getStatus()).isEqualTo(ChargeStatus.PAID);
        assertThat(charge.getMethod()).isEqualTo(PaymentMethod.PIX);
        assertThat(charge.getPaidOn()).isEqualTo(TODAY.minusDays(1));
    }

    @Test
    void semDataFoiPagaHoje() {
        Charge charge = chargeWith(ChargeStatus.PENDING, TODAY);

        charge.pay(PaymentMethod.CASH, null, TODAY);

        assertThat(charge.getPaidOn()).isEqualTo(TODAY);
    }

    @Test
    void recusaPagamentoNoFuturoSemMudarNada() {
        Charge charge = chargeWith(ChargeStatus.PENDING, TODAY);

        assertThatThrownBy(() -> charge.pay(PaymentMethod.PIX, TODAY.plusDays(1), TODAY))
                .isInstanceOf(InvalidDataException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_PAID_ON");
        assertThat(charge.getStatus()).isEqualTo(ChargeStatus.PENDING);
        assertThat(charge.getPaidOn()).isNull();
        assertThat(charge.getMethod()).isNull();
    }

    @ParameterizedTest
    @EnumSource(names = {"PAID", "CANCELLED"})
    void recusaBaixaNaPagaENaCancelada(ChargeStatus status) {
        Charge charge = chargeWith(status, TODAY);

        assertThatThrownBy(() -> charge.pay(PaymentMethod.PIX, TODAY, TODAY))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "CHARGE_NOT_OPEN");
        assertThat(charge.getStatus()).isEqualTo(status);
    }

    @Test
    void desfazerAQueJaVenceuVoltaParaAtrasada() {
        Charge charge = paid(TODAY.minusDays(1));

        charge.reopen(TODAY);

        assertThat(charge.getStatus()).isEqualTo(ChargeStatus.OVERDUE);
    }

    @Test
    void desfazerAQueVenceHojeOuDepoisVoltaParaPendente() {
        for (LocalDate dueDate : new LocalDate[] {TODAY, TODAY.plusDays(1)}) {
            Charge charge = paid(dueDate);

            charge.reopen(TODAY);

            assertThat(charge.getStatus()).isEqualTo(ChargeStatus.PENDING);
        }
    }

    @Test
    void desfazerApagaADataEAForma() {
        Charge charge = paid(TODAY);

        charge.reopen(TODAY);

        assertThat(charge.getPaidOn()).isNull();
        assertThat(charge.getMethod()).isNull();
    }

    @ParameterizedTest
    @EnumSource(names = {"PENDING", "OVERDUE", "CANCELLED"})
    void soDesfazAPaga(ChargeStatus status) {
        Charge charge = chargeWith(status, TODAY);

        assertThatThrownBy(() -> charge.reopen(TODAY))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "CHARGE_NOT_PAID");
        assertThat(charge.getStatus()).isEqualTo(status);
    }

    private Charge paid(LocalDate dueDate) {
        Charge charge = chargeWith(ChargeStatus.PENDING, dueDate);
        charge.pay(PaymentMethod.PIX, TODAY, TODAY);
        return charge;
    }

    /** Põe o status à força, para testar cada ponto de partida. */
    private Charge chargeWith(ChargeStatus status, LocalDate dueDate) {
        Charge charge = Charge.issue(UUID.randomUUID(), new Money(27000), dueDate);
        ReflectionTestUtils.setField(charge, "status", status);
        return charge;
    }
}
