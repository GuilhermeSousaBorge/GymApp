package com.gymapp.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.shared.error.BusinessException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

class EmailTest {

    @Test
    void aceitaEmailValido() {
        Email email = new Email("aluno@gymapp.com.br");

        assertThat(email.value()).isEqualTo("aluno@gymapp.com.br");
    }

    @Test
    void normalizaParaMinusculasESemEspacosNasPontas() {
        Email email = new Email("  Teste@Gmail.COM ");

        assertThat(email.value()).isEqualTo("teste@gmail.com");
    }

    @Test
    void doisEmailsQueSoMudamNaCapitalizacaoSaoIguais() {
        assertThat(new Email("Teste@gmail.com")).isEqualTo(new Email("teste@gmail.com"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "   ",
            "sem-arroba.com",
            "dois@@arroba.com",
            "com espaco@gymapp.com",
            "sem-dominio@",
            "@sem-usuario.com",
            "sem-ponto@gymapp"
    })
    void recusaEmailInvalido(String invalido) {
        assertThatThrownBy(() -> new Email(invalido))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_EMAIL")
                .hasFieldOrPropertyWithValue("status", HttpStatus.BAD_REQUEST);
    }

    @Test
    void recusaEmailComMaisDe254Caracteres() {
        String longo = "a".repeat(245) + "@gymapp.com"; // 256 caracteres

        assertThatThrownBy(() -> new Email(longo))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_EMAIL");
    }
}
