package com.gymapp.billing;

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
}
