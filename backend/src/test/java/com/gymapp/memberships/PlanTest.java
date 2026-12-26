package com.gymapp.memberships;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.shared.domain.Money;
import com.gymapp.shared.error.InvalidDataException;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Regras do Plan (B14), sem banco.
 *
 * O preço é o do período INTEIRO: trimestral de R$ 270 = Money(27000) com periodMonths 3.
 * Períodos aceitos: 1, 3 e 12 meses.
 */
class PlanTest {

    private static final Money PRICE = new Money(27000);

    @Test
    void planoNovoNasceAtivo() {
        Plan plan = Plan.create("Trimestral", PRICE, 3);

        assertThat(plan.getId()).isNotNull();
        assertThat(plan.getName()).isEqualTo("Trimestral");
        assertThat(plan.getPrice()).isEqualTo(PRICE);
        assertThat(plan.getPeriodMonths()).isEqualTo(3);
        assertThat(plan.isActive()).isTrue();
    }

    @Test
    void tiraEspacosDasPontasDoNome() {
        assertThat(Plan.create("  Mensal ", PRICE, 1).getName()).isEqualTo("Mensal");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 12})
    void aceitaMensalTrimestralEAnual(int months) {
        assertThat(Plan.create("Plano", PRICE, months).getPeriodMonths()).isEqualTo(months);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 2, 5, 13})
    void recusaOutrosPeriodos(int months) {
        assertRejected(() -> Plan.create("Plano", PRICE, months), "INVALID_PLAN_PERIOD");
    }

    @Test
    void recusaPrecoZeroOuNulo() {
        assertRejected(() -> Plan.create("Plano", new Money(0), 1), "INVALID_PLAN_PRICE");
        assertRejected(() -> Plan.create("Plano", null, 1), "INVALID_PLAN_PRICE");
    }

    @Test
    void recusaNomeVazioOuGrandeDemais() {
        assertRejected(() -> Plan.create(null, PRICE, 1), "INVALID_PLAN_NAME");
        assertRejected(() -> Plan.create("   ", PRICE, 1), "INVALID_PLAN_NAME");
        assertRejected(() -> Plan.create("a".repeat(81), PRICE, 1), "INVALID_PLAN_NAME");
    }

    @Test
    void editarTrocaOsTresCampos() {
        Plan plan = Plan.create("Trimestral", PRICE, 3);

        plan.update("Anual", new Money(99000), 12);

        assertThat(plan.getName()).isEqualTo("Anual");
        assertThat(plan.getPrice()).isEqualTo(new Money(99000));
        assertThat(plan.getPeriodMonths()).isEqualTo(12);
    }

    @Test
    void editarComDadoInvalidoNaoMudaNada() {
        Plan plan = Plan.create("Trimestral", PRICE, 3);

        // nome e preço são válidos, só o período não é: nada pode ter mudado
        assertRejected(() -> plan.update("Outro", new Money(100), 5), "INVALID_PLAN_PERIOD");

        assertThat(plan.getName()).isEqualTo("Trimestral");
        assertThat(plan.getPrice()).isEqualTo(PRICE);
        assertThat(plan.getPeriodMonths()).isEqualTo(3);
    }

    @Test
    void desativarEAtivar() {
        Plan plan = Plan.create("Mensal", PRICE, 1);

        plan.deactivate();
        assertThat(plan.isActive()).isFalse();

        plan.activate();
        assertThat(plan.isActive()).isTrue();
    }

    private static void assertRejected(ThrowingCallable action, String code) {
        assertThatThrownBy(action)
                .isInstanceOf(InvalidDataException.class)
                .hasFieldOrPropertyWithValue("code", code);
    }
}
