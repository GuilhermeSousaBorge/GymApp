package com.gymapp.memberships;

import com.gymapp.shared.domain.Money;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.UUID;

@Entity
@Table(name = "memberships")
public class Membership {

    @Id
    private UUID id;

    // só o id: Student é de outro módulo (people)
    @Column(nullable = false)
    private UUID studentId;

    // o objeto inteiro: Plan é deste módulo
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id")
    private Plan plan;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private MembershipStatus status;

    @Column(nullable = false, name = "price_cents")
    private Money price;

    @Column(nullable = false)
    private int periodMonths;

    @Column(nullable = false)
    private LocalDate startsOn;

    private LocalDate endsOn;

    @CreationTimestamp
    private ZonedDateTime createdAt;

    @UpdateTimestamp
    private ZonedDateTime updatedAt;

    protected Membership(){}

    /** startsOn pode vir nulo: aí começa em today. */
    public static Membership start(UUID studentId, Plan plan, LocalDate startsOn, LocalDate today){
        throw new UnsupportedOperationException("B15, passo 1: escreva as regras da matrícula");
    }

    public UUID getId() {
        return id;
    }

    public UUID getStudentId() {
        return studentId;
    }

    public Plan getPlan() {
        return plan;
    }

    public MembershipStatus getStatus() {
        return status;
    }

    public Money getPrice() {
        return price;
    }

    public int getPeriodMonths() {
        return periodMonths;
    }

    public LocalDate getStartsOn() {
        return startsOn;
    }

    public LocalDate getEndsOn() {
        return endsOn;
    }
}
