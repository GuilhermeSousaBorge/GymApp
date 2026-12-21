package com.gymapp.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZonedDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

/**
 * Regras do RefreshToken sem banco: rotação na mesma família, vencimento e revogação.
 */
class RefreshTokenTest {

    private static final String HASH_A = "a".repeat(64);
    private static final String HASH_B = "b".repeat(64);

    @Test
    void tokenNovoNaoEstaRevogadoNemVencido() {
        RefreshToken token = RefreshToken.issue(UUID.randomUUID(), HASH_A, ZonedDateTime.now().plusDays(30));

        assertThat(token.isRevoked()).isFalse();
        assertThat(token.isExpired()).isFalse();
    }

    @Test
    void tokenComValidadeNoPassadoEstaVencido() {
        RefreshToken token = RefreshToken.issue(UUID.randomUUID(), HASH_A, ZonedDateTime.now().minusMinutes(1));

        assertThat(token.isExpired()).isTrue();
    }

    @Test
    void revokeMarcaComoRevogado() {
        RefreshToken token = RefreshToken.issue(UUID.randomUUID(), HASH_A, ZonedDateTime.now().plusDays(30));

        token.revoke();

        assertThat(token.isRevoked()).isTrue();
        assertThat(token.getRevokedAt()).isNotNull();
    }

    @Test
    void rotateRevogaOAtualEDevolveUmNovoNaMesmaFamilia() {
        UUID userId = UUID.randomUUID();
        RefreshToken old = RefreshToken.issue(userId, HASH_A, ZonedDateTime.now().plusDays(30));
        ZonedDateTime newExpiry = ZonedDateTime.now().plusDays(30);

        RefreshToken next = old.rotate(HASH_B, newExpiry);

        assertThat(old.isRevoked()).isTrue();
        assertThat(next.isRevoked()).isFalse();
        assertThat(next.getId()).isNotEqualTo(old.getId());
        assertThat(next.getUserId()).isEqualTo(userId);
        // a família liga todos os tokens nascidos do mesmo login
        assertThat(next.getFamilyId()).isEqualTo(old.getFamilyId());
        assertThat(next.getTokenHash()).isEqualTo(HASH_B);
        assertThat(next.getExpiresAt()).isEqualTo(newExpiry);
    }

    @Test
    void cadaLoginComecaUmaFamiliaNova() {
        UUID userId = UUID.randomUUID();
        RefreshToken phone = RefreshToken.issue(userId, HASH_A, ZonedDateTime.now().plusDays(30));
        RefreshToken laptop = RefreshToken.issue(userId, HASH_B, ZonedDateTime.now().plusDays(30));

        assertThat(phone.getFamilyId()).isNotEqualTo(laptop.getFamilyId());
    }
}
