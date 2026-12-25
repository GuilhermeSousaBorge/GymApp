package com.gymapp.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.shared.domain.Email;
import com.gymapp.shared.error.BusinessException;

import org.junit.jupiter.api.Test;

/**
 * Regras de estado do User, sem banco: só a entidade e seus métodos.
 */
class UserTest {

    private static final String HASH = "{bcrypt}$2a$10$hashDeExemplo";

    @Test
    void conviteCriaUsuarioPendenteSemSenha() {
        User user = User.invite("Ana Souza", new Email("ana@gymapp.com"), Role.STUDENT);

        assertThat(user.getId()).isNotNull();
        assertThat(user.getName()).isEqualTo("Ana Souza");
        assertThat(user.getEmail()).isEqualTo(new Email("ana@gymapp.com"));
        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
        assertThat(user.getStatus()).isEqualTo(UserStatus.PENDING);
        assertThat(user.getPasswordHash()).isNull();
        assertThat(user.isActive()).isFalse();
    }

    @Test
    void cadaConviteGeraUmIdDiferente() {
        User a = User.invite("Ana", new Email("ana@gymapp.com"), Role.STUDENT);
        User b = User.invite("Bia", new Email("bia@gymapp.com"), Role.STUDENT);

        assertThat(a.getId()).isNotEqualTo(b.getId());
    }

    @Test
    void definirSenhaAtivaOUsuario() {
        User user = User.invite("Ana", new Email("ana@gymapp.com"), Role.STUDENT);

        user.definePassword(HASH);

        assertThat(user.getPasswordHash()).isEqualTo(HASH);
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.isActive()).isTrue();
    }

    @Test
    void usuarioAtivoPodeTrocarASenha() {
        User user = User.invite("Ana", new Email("ana@gymapp.com"), Role.STUDENT);
        user.definePassword(HASH);

        user.definePassword("{bcrypt}outroHash");

        assertThat(user.getPasswordHash()).isEqualTo("{bcrypt}outroHash");
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void desativarDeixaOUsuarioInativo() {
        User user = User.invite("Ana", new Email("ana@gymapp.com"), Role.INSTRUCTOR);
        user.definePassword(HASH);

        user.deactivate();

        assertThat(user.getStatus()).isEqualTo(UserStatus.INACTIVE);
        assertThat(user.isActive()).isFalse();
    }

    @Test
    void usuarioInativoNaoPodeDefinirSenha() {
        User user = User.invite("Ana", new Email("ana@gymapp.com"), Role.STUDENT);
        user.deactivate();

        assertThatThrownBy(() -> user.definePassword(HASH))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("code", "USER_INACTIVE");
        assertThat(user.getStatus()).isEqualTo(UserStatus.INACTIVE);
        assertThat(user.getPasswordHash()).isNull();
    }

    // ------------------------------------------------------------------ reativar (B13)

    @Test
    void reativarQuemTemSenhaVoltaParaAtivo() {
        User user = User.invite("Ana", new Email("ana@gymapp.com"), Role.STUDENT);
        user.definePassword(HASH);
        user.deactivate();

        user.reactivate();

        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.getPasswordHash()).isEqualTo(HASH);
    }

    @Test
    void reativarQuemNuncaDefiniuSenhaVoltaParaPendente() {
        User user = User.invite("Ana", new Email("ana@gymapp.com"), Role.STUDENT);
        user.deactivate();

        user.reactivate();

        assertThat(user.getStatus()).isEqualTo(UserStatus.PENDING);
        assertThat(user.getPasswordHash()).isNull();
    }

    @Test
    void reativarQuemNaoEstaInativoNaoMudaNada() {
        User pendente = User.invite("Ana", new Email("ana@gymapp.com"), Role.STUDENT);
        User ativo = User.invite("Bia", new Email("bia@gymapp.com"), Role.STUDENT);
        ativo.definePassword(HASH);

        pendente.reactivate();
        ativo.reactivate();

        assertThat(pendente.getStatus()).isEqualTo(UserStatus.PENDING);
        assertThat(ativo.getStatus()).isEqualTo(UserStatus.ACTIVE);
    }
}
