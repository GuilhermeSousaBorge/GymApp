package com.gymapp.memberships;

import com.gymapp.shared.domain.Money;
import com.gymapp.shared.error.ConflictException;
import com.gymapp.shared.error.InvalidDataException;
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

    @Version
    private Long version;

    @CreationTimestamp
    private ZonedDateTime createdAt;

    @UpdateTimestamp
    private ZonedDateTime updatedAt;

    protected Membership(){}

    private Membership(UUID studentId, Plan plan, LocalDate startsOn, LocalDate today){
        if(studentId == null) throw new InvalidDataException("Aluno inválido", "INVALID_STUDENT");
        if(plan == null || !plan.isActive()) throw new ConflictException("Plano inativo", "PLAN_INACTIVE");
        LocalDate date = startsOn == null ? today : startsOn;

        if(date.isBefore(today) || date.isAfter(today.plusDays(60))) throw new InvalidDataException("Data de início inválida", "INVALID_START_DATE");

        this.id = UUID.randomUUID();
        this.studentId = studentId;
        this.status = MembershipStatus.ACTIVE;
        this.price = plan.getPrice();
        this.plan = plan;
        this.periodMonths = plan.getPeriodMonths();
        this.startsOn = date;
        this.endsOn = null;
    }

    /** startsOn pode vir nulo: aí começa em today. */
    public static Membership start(UUID studentId, Plan plan, LocalDate startsOn, LocalDate today){
        return new Membership(studentId, plan, startsOn, today);
    }

    public void cancel(LocalDate today){
        if(this.status == MembershipStatus.CANCELLED) throw new ConflictException("A matrícula já estava cancelada", "MEMBERSHIP_ALREADY_CANCELLED");
        this.endsOn = today;
        this.status = MembershipStatus.CANCELLED;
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
