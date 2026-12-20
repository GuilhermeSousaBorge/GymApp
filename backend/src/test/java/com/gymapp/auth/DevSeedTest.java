package com.gymapp.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.shared.domain.Email;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

/**
 * Com o perfil dev ativo, o DevSeed cria o admin uma vez só.
 * Os valores vêm de app.seed.admin.* (definidos abaixo em properties).
 */
@DataJpaTest(properties = {
        "app.seed.admin.name=Admin de Teste",
        "app.seed.admin.email=admin@teste.local",
        "app.seed.admin.password=senha-do-admin"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, PasswordConfig.class, DevSeed.class})
@ActiveProfiles({"test", "dev"})
class DevSeedTest {

    @Autowired
    private DevSeed devSeed;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void criaOAdminAtivoComASenhaConfigurada() throws Exception {
        devSeed.run(new DefaultApplicationArguments());

        User admin = userRepository.findByEmail(new Email("admin@teste.local")).orElseThrow();

        assertThat(admin.getName()).isEqualTo("Admin de Teste");
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(admin.isActive()).isTrue();
        assertThat(passwordEncoder.matches("senha-do-admin", admin.getPasswordHash())).isTrue();
    }

    @Test
    void rodarDuasVezesNaoDuplicaOAdmin() throws Exception {
        devSeed.run(new DefaultApplicationArguments());
        devSeed.run(new DefaultApplicationArguments());

        long admins = userRepository.findAll().stream()
                .filter(user -> user.getEmail().equals(new Email("admin@teste.local")))
                .count();

        assertThat(admins).isEqualTo(1);
    }
}
