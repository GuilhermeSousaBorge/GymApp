package com.gymapp.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.ZonedDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

/**
 * B12: o token de senha (convite ou "esqueci a senha"), sem Spring e sem banco.
 *
 * Regras:
 * - nasce pendente (usedAt nulo) e só pode ser usado UMA vez;
 * - vencido ou já usado não serve mais (isUsable false);
 * - use() num token que não serve lança InvalidPasswordTokenException (400 INVALID_PASSWORD_TOKEN);
 * - invalidate() é o "cancelar" silencioso: usado quando um link novo substitui os antigos.
 */
class PasswordTokenTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String HASH = "a".repeat(64);

    @Test
    void nascePendenteEComOsDadosInformados() {
        ZonedDateTime expiresAt = ZonedDateTime.now().plusHours(1);

        PasswordToken token = PasswordToken.issue(USER_ID, HASH, PasswordTokenPurpose.RESET, expiresAt);

        assertThat(token.getId()).isNotNull();
        assertThat(token.getUserId()).isEqualTo(USER_ID);
        assertThat(token.getTokenHash()).isEqualTo(HASH);
        assertThat(token.getPurpose()).isEqualTo(PasswordTokenPurpose.RESET);
        assertThat(token.getExpiresAt()).isEqualTo(expiresAt);
        assertThat(token.getUsedAt()).isNull();
        assertThat(token.isUsable()).isTrue();
    }

    @Test
    void depoisDeUsadoNaoServeMais() {
        PasswordToken token = valid();

        token.use();

        assertThat(token.getUsedAt()).isNotNull();
        assertThat(token.isUsable()).isFalse();
    }

    @Test
    void usarDuasVezesLancaErro() {
        PasswordToken token = valid();
        token.use();

        assertThatThrownBy(token::use)
                .isInstanceOf(InvalidPasswordTokenException.class)
                .extracting("code").isEqualTo("INVALID_PASSWORD_TOKEN");
    }

    @Test
    void vencidoNaoServeENaoPodeSerUsado() {
        PasswordToken token = PasswordToken.issue(USER_ID, HASH, PasswordTokenPurpose.INVITE,
                ZonedDateTime.now().minusMinutes(1));

        assertThat(token.isUsable()).isFalse();
        assertThatThrownBy(token::use).isInstanceOf(InvalidPasswordTokenException.class);
    }

    @Test
    void invalidarCancelaSemLancarErroMesmoSeRepetido() {
        PasswordToken token = valid();

        token.invalidate();
        token.invalidate();

        assertThat(token.isUsable()).isFalse();
    }

    @Test
    void camposObrigatorios() {
        ZonedDateTime expiresAt = ZonedDateTime.now().plusHours(1);

        assertThatThrownBy(() -> PasswordToken.issue(null, HASH, PasswordTokenPurpose.INVITE, expiresAt))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> PasswordToken.issue(USER_ID, null, PasswordTokenPurpose.INVITE, expiresAt))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> PasswordToken.issue(USER_ID, HASH, null, expiresAt))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> PasswordToken.issue(USER_ID, HASH, PasswordTokenPurpose.INVITE, null))
                .isInstanceOf(NullPointerException.class);
    }

    private PasswordToken valid() {
        return PasswordToken.issue(USER_ID, HASH, PasswordTokenPurpose.INVITE, ZonedDateTime.now().plusDays(7));
    }
}
