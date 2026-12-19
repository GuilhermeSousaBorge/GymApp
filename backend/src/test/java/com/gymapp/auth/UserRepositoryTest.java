package com.gymapp.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.shared.domain.Email;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

/**
 * Testa o mapeamento JPA contra o Postgres de verdade (Testcontainers), com a V1 do Flyway aplicada.
 * Se um campo da entidade não bater com a tabela, o ddl-auto: validate já falha ao subir o contexto.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void salvaERecarregaTodosOsCamposDoBanco() {
        User user = User.invite("Ana Souza", new Email("ana@gymapp.com"), Role.INSTRUCTOR);
        user.definePassword("{bcrypt}hash");
        userRepository.saveAndFlush(user);
        entityManager.clear(); // esquece o cache para ler de novo do banco

        User reloaded = userRepository.findById(user.getId()).orElseThrow();

        assertThat(reloaded.getName()).isEqualTo("Ana Souza");
        assertThat(reloaded.getEmail()).isEqualTo(new Email("ana@gymapp.com"));
        assertThat(reloaded.getRole()).isEqualTo(Role.INSTRUCTOR);
        assertThat(reloaded.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(reloaded.getPasswordHash()).isEqualTo("{bcrypt}hash");
        assertThat(reloaded.getCreatedAt()).isNotNull();
        assertThat(reloaded.getUpdatedAt()).isNotNull();
    }

    @Test
    void usuarioConvidadoPodeSerSalvoSemSenha() {
        User user = User.invite("Bia", new Email("bia@gymapp.com"), Role.STUDENT);

        userRepository.saveAndFlush(user);

        assertThat(userRepository.findById(user.getId())).isPresent();
    }

    @Test
    void buscaPorEmailIgnorandoMaiusculas() {
        userRepository.saveAndFlush(User.invite("Ana", new Email("ana@gymapp.com"), Role.STUDENT));

        assertThat(userRepository.findByEmail(new Email("ANA@GymApp.com"))).isPresent();
        assertThat(userRepository.findByEmail(new Email("outra@gymapp.com"))).isEmpty();
    }

    @Test
    void existsByEmailDizSeOEmailJaEstaCadastrado() {
        userRepository.saveAndFlush(User.invite("Ana", new Email("ana@gymapp.com"), Role.STUDENT));

        assertThat(userRepository.existsByEmail(new Email("ana@gymapp.com"))).isTrue();
        assertThat(userRepository.existsByEmail(new Email("outra@gymapp.com"))).isFalse();
    }

    @Test
    void bancoRecusaEmailDuplicado() {
        userRepository.saveAndFlush(User.invite("Ana", new Email("ana@gymapp.com"), Role.STUDENT));

        User duplicado = User.invite("Outra Ana", new Email("ana@gymapp.com"), Role.STUDENT);

        assertThatThrownBy(() -> userRepository.saveAndFlush(duplicado))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
