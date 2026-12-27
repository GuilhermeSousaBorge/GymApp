package com.gymapp.shared.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.User;
import com.gymapp.auth.UserRepository;
import com.gymapp.shared.domain.Email;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * B16, passo 2: AuditService.record(actorId, action, entityId, reason).
 *
 *   - grava uma linha, com a hora vinda do Clock
 *   - só funciona DENTRO da transação de quem chama; fora de uma, recusa
 *
 * NÃO é @Transactional: a transação do teste esconderia a segunda regra.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class AuditServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T00:30:00Z");

    @Autowired
    private AuditService auditService;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionTemplate transaction;

    @TestBean
    private Clock clock;

    static Clock clock() {
        return Clock.fixed(NOW, ZoneId.of("America/Sao_Paulo"));
    }

    private final UUID entityId = UUID.randomUUID();
    private User admin;

    @BeforeEach
    void setUp() {
        admin = userRepository.save(User.invite("Recepção", new Email("recepcao@gymapp.com"), Role.ADMIN));
    }

    @AfterEach
    void cleanUp() {
        auditLogRepository.deleteAll();
        userRepository.deleteById(admin.getId());
    }

    @Test
    void gravaQuemOQueQuandoEPorQue() {
        transaction.executeWithoutResult(tx ->
                auditService.record(admin.getId(), AuditAction.MEMBERSHIP_CANCELLED, entityId, "Mudou de cidade"));

        assertThat(auditLogRepository.findAll()).singleElement().satisfies(log -> {
            assertThat(log.getActorId()).isEqualTo(admin.getId());
            assertThat(log.getAction()).isEqualTo(AuditAction.MEMBERSHIP_CANCELLED);
            assertThat(log.getEntity()).isEqualTo("MEMBERSHIP");
            assertThat(log.getEntityId()).isEqualTo(entityId);
            assertThat(log.getReason()).isEqualTo("Mudou de cidade");
            assertThat(log.getAt().toInstant()).isEqualTo(NOW);
        });
    }

    @Test
    void foraDeUmaTransacaoRecusa() {
        assertThatThrownBy(() -> auditService.record(admin.getId(), AuditAction.MEMBERSHIP_CANCELLED, entityId, "Sem transação"))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThat(auditLogRepository.count()).isZero();
    }
}
