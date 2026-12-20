package com.gymapp.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.shared.domain.Email;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Sem o perfil dev (como em produção), o DevSeed nem é criado.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, PasswordConfig.class, DevSeed.class})
@ActiveProfiles("test")
class DevSeedProfileTest {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Test
    void foraDoPerfilDevNaoExisteSeedNemAdmin() {
        assertThat(context.getBeanProvider(DevSeed.class).getIfAvailable()).isNull();
        assertThat(userRepository.findByEmail(new Email("admin@gymapp.local"))).isEmpty();
    }
}
