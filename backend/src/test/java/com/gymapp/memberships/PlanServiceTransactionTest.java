package com.gymapp.memberships;

import static org.assertj.core.api.Assertions.assertThat;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.shared.domain.Money;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * B14: o PlanService grava sozinho o que muda.
 *
 * Esta classe NÃO é @Transactional de propósito. O PlanControllerTest é, e a transação
 * dele cobriria um @Transactional esquecido no service: lá o teste passaria, e na
 * aplicação de verdade a mudança se perderia sem erro nenhum.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class PlanServiceTransactionTest {

    @Autowired
    private PlanService planService;

    @Autowired
    private PlanRepository planRepository;

    private UUID planId;

    @BeforeEach
    void setUp() {
        planId = planRepository.save(Plan.create("Mensal", new Money(9990), 1)).getId();
    }

    @AfterEach
    void cleanUp() {
        planRepository.deleteAll();
    }

    @Test
    void desativarEAtivarFicamGravados() {
        planService.deactivate(planId);
        assertThat(saved().isActive()).isFalse();

        planService.activate(planId);
        assertThat(saved().isActive()).isTrue();
    }

    @Test
    void editarFicaGravado() {
        planService.edit(planId, new PlanRequest("Mensal 2027", 10990L, 1));

        assertThat(saved().getName()).isEqualTo("Mensal 2027");
        assertThat(saved().getPrice()).isEqualTo(new Money(10990));
    }

    private Plan saved() {
        return planRepository.findById(planId).orElseThrow();
    }
}
