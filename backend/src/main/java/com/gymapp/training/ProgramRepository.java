package com.gymapp.training;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProgramRepository extends JpaRepository<Program, UUID> {

    Optional<Program> findByStudentIdAndStatus(UUID studentId, ProgramStatus status);
}
