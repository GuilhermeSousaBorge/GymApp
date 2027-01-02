package com.gymapp.people;

import com.gymapp.shared.domain.Cpf;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface StudentRepository extends JpaRepository<Student, UUID> {

    boolean existsByCpf(Cpf cpf);

    @Query("""
    select new com.gymapp.people.StudentSummaryResponse(s.id, u.name, u.email, s.cpf, s.instructorId, u.status)
    from Student s join com.gymapp.auth.User u on u.id = s.userId
    where lower(u.name) like lower(concat('%', :q, '%'))
    or lower(cast(u.email as string)) like lower(concat('%', :q, '%'))
    order by u.name
    """)
    Page<StudentSummaryResponse> search(String q, Pageable pageable);

    @Query("""
    select new com.gymapp.people.StudentSummaryResponse(s.id, u.name, u.email, s.cpf, s.instructorId, u.status)
    from Student s join com.gymapp.auth.User u on u.id = s.userId
    where s.instructorId = :instructorId and (lower(u.name) like lower(concat('%', :q, '%'))
    or lower(cast(u.email as string)) like lower(concat('%', :q, '%')))
    order by u.name
    """)
    Page<StudentSummaryResponse> searchByInstructor(UUID instructorId, String q, Pageable pageable);

    Optional<Student> findByUserId(UUID userId);

    Optional<Student> findByIdAndInstructorId(UUID id, UUID instructorId);
}

