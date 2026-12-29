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

    /**
     * A lista da academia. status nulo traz todas; q vazio também.
     * O join por "on" cruza módulos só para LER: gravar continua passando pelo Service de cada um.
     */
    @Query("""
    select new com.gymapp.memberships.MembershipSummaryResponse(
        m.id, s.id, u.name, p.name, m.price, m.periodMonths, m.status, m.startsOn, m.endsOn)
    from Membership m
    join m.plan p
    join com.gymapp.people.Student s on s.id = m.studentId
    join com.gymapp.auth.User u on u.id = s.userId
    where (:status is null or m.status = :status)
    and lower(u.name) like lower(concat('%', :q, '%'))
    order by u.name, m.startsOn desc, m.id
    """)
    Page<MembershipSummaryResponse> search(MembershipStatus status, String q, Pageable pageable);

    /** userId é o id do usuário; a matrícula guarda o do aluno, por isso o join com Student. */
    @Query("""
    select m from Membership m join fetch m.plan
    join com.gymapp.people.Student s on s.id = m.studentId
    where s.userId = :userId and m.status = com.gymapp.memberships.MembershipStatus.ACTIVE
    """)
    Optional<Membership> findActiveByUserId(UUID userId);

    List<Membership> findAllByStatus(MembershipStatus status);

    Optional<Membership> findByStudentIdAndStatus(UUID studentId, MembershipStatus status);
}
