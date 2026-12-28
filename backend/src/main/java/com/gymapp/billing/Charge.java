package com.gymapp.billing;

import com.gymapp.shared.domain.Money;
import com.gymapp.shared.error.ConflictException;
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

    // as duas só existem na mensalidade paga
    private LocalDate paidOn;

    @Column(length = 20)
    @Enumerated(EnumType.STRING)
    private PaymentMethod method;

    @CreationTimestamp
    private ZonedDateTime createdAt;

    @UpdateTimestamp
    private ZonedDateTime updatedAt;

    protected Charge(){}

    private Charge(UUID membershipId, Money amount, LocalDate dueDate){


        this.id = UUID.randomUUID();
        this.membershipId = membershipId;
        this.amount = amount;
        this.dueDate = dueDate;
        this.status = ChargeStatus.PENDING;
    }

    /** Nasce PENDING. */
    public static Charge issue(UUID membershipId, Money amount, LocalDate dueDate){
        return new Charge(membershipId, amount, dueDate);
    }

    /** Só vale para a que está em aberto (PENDING ou OVERDUE). */
    public void cancel(){
        if(this.status == ChargeStatus.PAID || this.status == ChargeStatus.CANCELLED) throw new ConflictException("Não é possível cancelar uma conta que não esta aberta", "CHARGE_NOT_OPEN");
        this.status = ChargeStatus.CANCELLED;
    }

    /** Só vale para a que está em aberto. paidOn pode vir nulo: aí foi paga em today. */
    public void pay(PaymentMethod method, LocalDate paidOn, LocalDate today){
        throw new UnsupportedOperationException("B18, passo 1");
    }

    /** Desfaz a baixa. Só vale para a paga. */
    public void reopen(LocalDate today){
        throw new UnsupportedOperationException("B18, passo 1");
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

    public LocalDate getPaidOn() {
        return paidOn;
    }

    public PaymentMethod getMethod() {
        return method;
    }
}
