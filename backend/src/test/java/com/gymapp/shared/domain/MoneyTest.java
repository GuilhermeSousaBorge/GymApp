package com.gymapp.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.shared.error.InvalidDataException;

import org.junit.jupiter.api.Test;

/**
 * Money (B14): dinheiro em centavos, num long. Nunca double.
 *
 * new Money(27000) é R$ 270,00. Negativo não existe (400 INVALID_MONEY). Zero existe.
 * O MoneyConverter grava como BIGINT.
 */
class MoneyTest {

    private final MoneyConverter converter = new MoneyConverter();

    @Test
    void guardaOValorEmCentavos() {
        assertThat(new Money(27000).cents()).isEqualTo(27000L);
    }

    @Test
    void valoresIguaisSaoOMesmoDinheiro() {
        assertThat(new Money(9990)).isEqualTo(new Money(9990)).isNotEqualTo(new Money(9991));
    }

    @Test
    void zeroEValido() {
        assertThat(new Money(0).cents()).isZero();
    }

    @Test
    void negativoNaoExiste() {
        assertThatThrownBy(() -> new Money(-1))
                .isInstanceOf(InvalidDataException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_MONEY");
    }

    @Test
    void converterVaiEVoltaDoBanco() {
        assertThat(converter.convertToDatabaseColumn(new Money(27000))).isEqualTo(27000L);
        assertThat(converter.convertToEntityAttribute(27000L)).isEqualTo(new Money(27000));
    }

    @Test
    void converterMantemNulo() {
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }
}
