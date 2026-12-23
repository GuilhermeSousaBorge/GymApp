package com.gymapp.auth;

import com.gymapp.shared.domain.Email;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(Email email);

    boolean existsByEmail(Email email);

    /** Usuários de um papel, buscando por parte do nome ou do e-mail, ordenados por nome. */
    @Query("""
            select u from User u
            where u.role = :role
              and (lower(u.name) like lower(concat('%', :q, '%'))
                   or lower(cast(u.email as string)) like lower(concat('%', :q, '%')))
            order by u.name
            """)
    Page<User> searchByRole(Role role, String q, Pageable pageable);
}
