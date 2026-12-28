package com.gymapp.billing;

import com.gymapp.shared.domain.Money;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.UUID;

/** Uma mensalidade: a cobrança de um período da matrícula. */
@Entity
@Table(name = "charges")
public class Charge {

    @Id
    private UUID id;

    // só o id: Membership é de outro módulo (memberships)
    @Column(nullable = false)
    private UUID membershipId;

    @Column(nullable = false, name = "amount_cents")
    private Money amount;

    @Column(nullable = false)
    private LocalDate dueDate;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private ChargeStatus status;

    @CreationTimestamp
    private ZonedDateTime createdAt;

    @UpdateTimestamp
    private ZonedDateTime updatedAt;

    protected Charge(){}

    /** Nasce PENDING. */
    public static Charge issue(UUID membershipId, Money amount, LocalDate dueDate){
        throw new UnsupportedOperationException("B17, passo 2");
    }

    /** Só vale para a que está em aberto (PENDING ou OVERDUE). */
    public void cancel(){
        throw new UnsupportedOperationException("B17, passo 2");
    }

    public UUID getId() {
        return id;
    }

    public UUID getMembershipId() {
        return membershipId;
    }

    public Money getAmount() {
        return amount;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public ChargeStatus getStatus() {
        return status;
    }
}
