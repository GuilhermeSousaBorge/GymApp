package com.gymapp.memberships;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MembershipRepository extends JpaRepository<Membership, UUID> {

    boolean existsByStudentIdAndStatus(UUID studentId, MembershipStatus status);

    /** Da mais nova para a mais antiga. O join fetch traz o plano junto, sem uma consulta por linha. */
    @Query("""
    select m from Membership m join fetch m.plan
    where m.studentId = :studentId
    order by m.startsOn desc, m.createdAt desc
    """)
    Page<Membership> findHistory(UUID studentId, Pageable pageable);

    List<Membership> findAllByStatus(MembershipStatus status);

    Optional<Membership> findByStudentIdAndStatus(UUID studentId, MembershipStatus status);
}
