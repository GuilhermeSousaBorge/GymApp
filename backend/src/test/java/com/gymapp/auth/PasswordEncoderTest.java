package com.gymapp.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * O bean de PasswordEncoder vem do PasswordConfig. Aqui ele é criado direto, sem Spring.
 */
class PasswordEncoderTest {

    private final PasswordEncoder encoder = new PasswordConfig().passwordEncoder();

    @Test
    void hashLevaOPrefixoDoAlgoritmo() {
        // o prefixo permite trocar de algoritmo no futuro sem invalidar as senhas antigas
        assertThat(encoder.encode("segredo123")).startsWith("{bcrypt}");
    }

    @Test
    void hashNuncaEAPropriaSenha() {
        assertThat(encoder.encode("segredo123")).doesNotContain("segredo123");
    }

    @Test
    void confereSenhaCertaERecusaSenhaErrada() {
        String hash = encoder.encode("segredo123");

        assertThat(encoder.matches("segredo123", hash)).isTrue();
        assertThat(encoder.matches("Segredo123", hash)).isFalse();
    }

    @Test
    void mesmaSenhaGeraHashesDiferentes() {
        // cada hash tem um "salt" aleatório: duas pessoas com a mesma senha não têm o mesmo hash
        assertThat(encoder.encode("segredo123")).isNotEqualTo(encoder.encode("segredo123"));
    }
}
