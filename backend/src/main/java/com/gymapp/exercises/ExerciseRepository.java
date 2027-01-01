package com.gymapp.exercises;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface ExerciseRepository extends JpaRepository<Exercise, UUID> {

    @Query("""
    select e from Exercise e
        where (:active is null or e.active = :active) and
        lower(e.name) like lower(concat('%', :q, '%')) and
        (:muscleGroup is null or e.muscleGroup = :muscleGroup)
        order by e.name, e.id
    """)
    Page<Exercise> search(MuscleGroup muscleGroup, Boolean active, String q, Pageable pageable);
}
