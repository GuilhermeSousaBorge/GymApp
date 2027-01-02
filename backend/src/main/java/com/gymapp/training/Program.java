package com.gymapp.training;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * A ficha do aluno. É a raiz do agregado: treinos e exercícios só são criados e gravados
 * através dela, por isso só existe ProgramRepository.
 */
@Entity
@Table(name = "programs")
public class Program {

    static final int MAX_WORKOUTS = 7;

    @Id
    private UUID id;

    // só o id: Student é de outro módulo (people)
    @Column(nullable = false)
    private UUID studentId;

    // o usuário que montou, e não o aluno dono: os dois podem ser a mesma pessoa
    @Column(nullable = false)
    private UUID createdBy;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 200)
    private String goal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProgramStatus status;

    // cascade: gravar a ficha grava os treinos, e cada treino grava os exercícios dele
    @OneToMany(mappedBy = "program", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<Workout> workouts = new ArrayList<>();

    @Version
    private Long version;

    @CreationTimestamp
    private ZonedDateTime createdAt;

    @UpdateTimestamp
    private ZonedDateTime updatedAt;

    protected Program() {
    }

    private Program(UUID studentId, UUID createdBy, ProgramRequest request) {
        throw new UnsupportedOperationException("B22, passo 2");
    }

    /** createdBy é o id do usuário que está montando a ficha. */
    public static Program create(UUID studentId, UUID createdBy, ProgramRequest request) {
        return new Program(studentId, createdBy, request);
    }

    public void archive() {
        throw new UnsupportedOperationException("B22, passo 2");
    }

    public UUID getId() {
        return id;
    }

    public UUID getStudentId() {
        return studentId;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public String getName() {
        return name;
    }

    public String getGoal() {
        return goal;
    }

    public ProgramStatus getStatus() {
        return status;
    }

    /** Só para leitura: quem muda a lista é a própria entidade. */
    public List<Workout> getWorkouts() {
        return Collections.unmodifiableList(workouts);
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }

    public ZonedDateTime getUpdatedAt() {
        return updatedAt;
    }
}
