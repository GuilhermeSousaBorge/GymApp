package com.gymapp.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Os converters traduzem o tipo do Java para a coluna do banco e de volta.
 * Coluna nula precisa virar null (campos opcionais), não exceção.
 */
class ConvertersTest {

    private final EmailConverter emailConverter = new EmailConverter();
    private final CpfConverter cpfConverter = new CpfConverter();

    @Test
    void emailVaiParaOBancoComoTexto() {
        assertThat(emailConverter.convertToDatabaseColumn(new Email("aluno@gymapp.com")))
                .isEqualTo("aluno@gymapp.com");
    }

    @Test
    void emailVoltaDoBancoComoTipo() {
        assertThat(emailConverter.convertToEntityAttribute("aluno@gymapp.com"))
                .isEqualTo(new Email("aluno@gymapp.com"));
    }

    @Test
    void cpfVaiParaOBancoSoComDigitos() {
        assertThat(cpfConverter.convertToDatabaseColumn(new Cpf("529.982.247-25")))
                .isEqualTo("52998224725");
    }

    @Test
    void cpfVoltaDoBancoComoTipo() {
        assertThat(cpfConverter.convertToEntityAttribute("52998224725"))
                .isEqualTo(new Cpf("52998224725"));
    }

    @Test
    void nuloContinuaNuloNosDoisSentidos() {
        assertThat(emailConverter.convertToDatabaseColumn(null)).isNull();
        assertThat(emailConverter.convertToEntityAttribute(null)).isNull();
        assertThat(cpfConverter.convertToDatabaseColumn(null)).isNull();
        assertThat(cpfConverter.convertToEntityAttribute(null)).isNull();
    }
}
