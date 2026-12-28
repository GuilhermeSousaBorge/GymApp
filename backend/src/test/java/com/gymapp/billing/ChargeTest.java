package com.gymapp.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.shared.domain.Money;
import com.gymapp.shared.error.ConflictException;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;

/** B17, passo 2: a mensalidade nasce pendente, e só a que está em aberto pode ser cancelada. */
class ChargeTest {

    private static final UUID MEMBERSHIP = UUID.randomUUID();
    private static final LocalDate DUE_DATE = LocalDate.of(2027, 1, 9);

    @Test
    void nascePendente() {
        Charge charge = Charge.issue(MEMBERSHIP, new Money(27000), DUE_DATE);

        assertThat(charge.getId()).isNotNull();
        assertThat(charge.getMembershipId()).isEqualTo(MEMBERSHIP);
        assertThat(charge.getAmount()).isEqualTo(new Money(27000));
        assertThat(charge.getDueDate()).isEqualTo(DUE_DATE);
        assertThat(charge.getStatus()).isEqualTo(ChargeStatus.PENDING);
    }

    @ParameterizedTest
    @EnumSource(names = {"PENDING", "OVERDUE"})
    void cancelaAQueEstaEmAberto(ChargeStatus status) {
        Charge charge = chargeWith(status);

        charge.cancel();

        assertThat(charge.getStatus()).isEqualTo(ChargeStatus.CANCELLED);
    }

    @ParameterizedTest
    @EnumSource(names = {"PAID", "CANCELLED"})
    void recusaCancelarAPagaEAJaCancelada(ChargeStatus status) {
        Charge charge = chargeWith(status);

        assertThatThrownBy(charge::cancel)
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "CHARGE_NOT_OPEN");
        assertThat(charge.getStatus()).isEqualTo(status);
    }

    /** OVERDUE e PAID só ganham método próprio nos próximos blocos; até lá o teste põe o status à força. */
    private Charge chargeWith(ChargeStatus status) {
        Charge charge = Charge.issue(MEMBERSHIP, new Money(27000), DUE_DATE);
        ReflectionTestUtils.setField(charge, "status", status);
        return charge;
    }
}
