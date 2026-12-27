package com.gymapp.memberships;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.shared.domain.Money;
import com.gymapp.shared.error.ConflictException;
import com.gymapp.shared.error.InvalidDataException;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * B15, passo 1: as regras da matrícula, sem banco e sem Spring.
 *
 * Membership.start(studentId, plan, startsOn, today)
 *   - nasce ACTIVE, sem data de fim, com preço e período COPIADOS do plano
 *   - startsOn nulo vira today; aceita de today até today + 60 dias
 *   - plano inativo → ConflictException PLAN_INACTIVE
 *   - data fora do intervalo → InvalidDataException INVALID_START_DATE
 */
class MembershipTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 9);
    private static final UUID STUDENT = UUID.randomUUID();

    private final Plan plan = Plan.create("Trimestral", new Money(27000), 3);

    @Test
    void nasceAtivaComOsDadosDoPlano() {
        Membership membership = Membership.start(STUDENT, plan, TODAY, TODAY);

        assertThat(membership.getId()).isNotNull();
        assertThat(membership.getStudentId()).isEqualTo(STUDENT);
        assertThat(membership.getPlan()).isSameAs(plan);
        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
        assertThat(membership.getPrice()).isEqualTo(new Money(27000));
        assertThat(membership.getPeriodMonths()).isEqualTo(3);
        assertThat(membership.getStartsOn()).isEqualTo(TODAY);
        assertThat(membership.getEndsOn()).isNull();
    }

    @Test
    void mudarOPlanoNaoMudaAMatricula() {
        Membership membership = Membership.start(STUDENT, plan, TODAY, TODAY);

        plan.update("Anual", new Money(99000), 12);

        assertThat(membership.getPrice()).isEqualTo(new Money(27000));
        assertThat(membership.getPeriodMonths()).isEqualTo(3);
    }

    @Test
    void semDataComecaHoje() {
        assertThat(Membership.start(STUDENT, plan, null, TODAY).getStartsOn()).isEqualTo(TODAY);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 60})
    void aceitaDeHojeAte60DiasAFrente(int days) {
        LocalDate startsOn = TODAY.plusDays(days);

        assertThat(Membership.start(STUDENT, plan, startsOn, TODAY).getStartsOn()).isEqualTo(startsOn);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 61})
    void recusaDataForaDoIntervalo(int days) {
        assertThatThrownBy(() -> Membership.start(STUDENT, plan, TODAY.plusDays(days), TODAY))
                .isInstanceOf(InvalidDataException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_START_DATE");
    }

    @Test
    void recusaPlanoInativo() {
        plan.deactivate();

        assertThatThrownBy(() -> Membership.start(STUDENT, plan, TODAY, TODAY))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "PLAN_INACTIVE");
    }
}
