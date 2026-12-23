package com.gymapp.people;

import com.gymapp.shared.domain.Cpf;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface StudentRepository extends JpaRepository<Student, UUID> {

    boolean existsByCpf(Cpf cpf);
}
