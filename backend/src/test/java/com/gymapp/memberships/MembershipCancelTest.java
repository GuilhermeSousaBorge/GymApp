package com.gymapp.memberships;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymapp.shared.domain.Money;
import com.gymapp.shared.error.ConflictException;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;

/**
 * B16, passo 1: Membership.cancel(today), sem banco e sem Spring.
 *
 *   - vira CANCELLED e endsOn recebe today (o cancelamento vale na hora)
 *   - já cancelada → ConflictException MEMBERSHIP_ALREADY_CANCELLED, e nada muda
 */
class MembershipCancelTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 9);

    private final Membership membership =
            Membership.start(UUID.randomUUID(), Plan.create("Trimestral", new Money(27000), 3), TODAY, TODAY);

    @Test
    void cancelarEncerraHoje() {
        membership.cancel(TODAY.plusDays(10));

        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.CANCELLED);
        assertThat(membership.getEndsOn()).isEqualTo(TODAY.plusDays(10));
        assertThat(membership.getStartsOn()).isEqualTo(TODAY);
    }

    @Test
    void cancelarDeNovoERecusadoENaoMudaAData() {
        membership.cancel(TODAY.plusDays(10));

        assertThatThrownBy(() -> membership.cancel(TODAY.plusDays(20)))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "MEMBERSHIP_ALREADY_CANCELLED");
        assertThat(membership.getEndsOn()).isEqualTo(TODAY.plusDays(10));
    }
}
