package com.gymapp.billing;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ChargeRepository extends JpaRepository<Charge, UUID> {

    List<Charge> findByMembershipIdAndStatusAndDueDateAfter(UUID membershipId, ChargeStatus status, LocalDate dueDate);

    @Query("select c.dueDate from Charge c where c.membershipId = :membershipId")
    Set<LocalDate> findDueDate(UUID membershipId);

    @Modifying
    @Query("""
    update Charge c set c.status = com.gymapp.billing.ChargeStatus.OVERDUE, c.version = c.version + 1
    where c.status = com.gymapp.billing.ChargeStatus.PENDING and c.dueDate < :today
    """)
    int markOverdue(LocalDate today);

    @Query("""
    select new com.gymapp.billing.ChargeSummaryResponse(
        c.id, s.id, u.name, c.amount, c.dueDate, c.status, c.paidOn, c.method)
    from Charge c
    join com.gymapp.memberships.Membership m on m.id = c.membershipId
    join com.gymapp.people.Student s on s.id = m.studentId
    join com.gymapp.auth.User u on u.id = s.userId
    where (:status is null or c.status = :status)
    and lower(u.name) like lower(concat('%', :q, '%'))
    and (cast(:from as LocalDate) is null or c.dueDate >= :from)
    and (cast(:to as LocalDate) is null or c.dueDate <= :to)
    order by c.dueDate, u.name, c.id
    """)
    Page<ChargeSummaryResponse> search(ChargeStatus status, LocalDate from, LocalDate to, String q, Pageable pageable);

    @Query("""
    select coalesce(sum(c.amount), 0) from Charge c
    where c.status = com.gymapp.billing.ChargeStatus.PAID
    and c.paidOn between :from and :to
    """)
    long sumReceived(LocalDate from, LocalDate to);

    @Query("""
    select coalesce(sum(c.amount), 0) from Charge c
    where c.status = com.gymapp.billing.ChargeStatus.PENDING
    and c.dueDate between :from and :to
    """)
    long sumPending(LocalDate from, LocalDate to);

    @Query("""
    select coalesce(sum(c.amount), 0) from Charge c
    where c.status = com.gymapp.billing.ChargeStatus.OVERDUE
    """)
    long sumOverdue();

    @Query("""
    select c from Charge c
    join com.gymapp.memberships.Membership m on m.id = c.membershipId
    join com.gymapp.people.Student s on s.id = m.studentId
    where s.userId = :userId
    order by c.dueDate desc, c.id
    """)
    Page<Charge> findByUserId(UUID userId, Pageable pageable);
}
