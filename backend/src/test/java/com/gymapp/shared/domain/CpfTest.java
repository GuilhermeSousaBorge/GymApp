package com.gymapp.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.shared.error.BusinessException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

class CpfTest {

    // CPFs com dígitos verificadores corretos (gerados para teste, não são de ninguém)
    @ParameterizedTest
    @ValueSource(strings = {"52998224725", "11144477735", "12345678909"})
    void aceitaCpfValidoSoComDigitos(String valido) {
        assertThat(new Cpf(valido).value()).isEqualTo(valido);
    }

    @Test
    void aceitaCpfComMascaraEGuardaSoOsDigitos() {
        Cpf cpf = new Cpf("529.982.247-25");

        assertThat(cpf.value()).isEqualTo("52998224725");
    }

    @Test
    void cpfComESemMascaraSaoIguais() {
        assertThat(new Cpf("529.982.247-25")).isEqualTo(new Cpf("52998224725"));
    }

    @Test
    void formataComMascara() {
        assertThat(new Cpf("52998224725").formatted()).isEqualTo("529.982.247-25");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "   ",
            "5299822472",      // 10 dígitos
            "529982247250",    // 12 dígitos
            "5299822472a",     // letra
            "52998224724",     // segundo dígito verificador errado
            "52998224735",     // primeiro dígito verificador errado
            "11111111111",     // todos iguais: passa na conta, mas é inválido
            "00000000000"
    })
    void recusaCpfInvalido(String invalido) {
        assertThatThrownBy(() -> new Cpf(invalido))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_CPF")
                .hasFieldOrPropertyWithValue("status", HttpStatus.BAD_REQUEST);
    }
}
