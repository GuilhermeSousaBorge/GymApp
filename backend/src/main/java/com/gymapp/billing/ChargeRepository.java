package com.gymapp.billing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ChargeRepository extends JpaRepository<Charge, UUID> {

    List<Charge> findByMembershipIdAndStatusAndDueDateAfter(UUID membershipId, ChargeStatus status, LocalDate dueDate);
}
