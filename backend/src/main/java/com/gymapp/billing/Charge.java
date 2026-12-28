package com.gymapp.billing;

import com.gymapp.shared.domain.Money;
import com.gymapp.shared.error.ConflictException;
import com.gymapp.shared.error.InvalidDataException;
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

    @Version
    private Long version;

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
        checkStatus();
        this.status = ChargeStatus.CANCELLED;
    }

    /** Só vale para a que está em aberto. paidOn pode vir nulo: aí foi paga em today. */
    public void pay(PaymentMethod method, LocalDate paidOn, LocalDate today){
        checkStatus();
        LocalDate date = paidOn == null ? today : paidOn;
        if(method == null) throw new InvalidDataException("Método de pagamento inválido", "INVALID_PAY_METHOD");
        if(date.isAfter(today)) throw new InvalidDataException("Data de pagamento não pode ser posterior ao dia de hoje", "INVALID_PAID_ON");
        this.status = ChargeStatus.PAID;
        this.paidOn = date;
        this.method = method;
    }

    /** Desfaz a baixa. Só vale para a paga. */
    public void reopen(LocalDate today){
        if(this.status != ChargeStatus.PAID) throw new ConflictException("A mensalidade não está paga", "CHARGE_NOT_PAID");
        this.status = this.dueDate.isBefore(today) ? ChargeStatus.OVERDUE : ChargeStatus.PENDING;
        this.paidOn = null;
        this.method = null;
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

    private void checkStatus(){
        if(this.status == ChargeStatus.PAID || this.status == ChargeStatus.CANCELLED) throw  new ConflictException("A mensalidade não esta em aberto", "CHARGE_NOT_OPEN");
    }
}
