package com.gymapp.exercises;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.ZonedDateTime;
import java.util.UUID;

@Entity
@Table(name = "exercises")
public class Exercise {

    @Id
    private UUID id;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MuscleGroup muscleGroup;

    @Column(length = 80)
    private String equipment;

    private String instructions;

    @Column(length = 500)
    private String videoUrl;

    @Column(nullable = false)
    private boolean active;

    @CreationTimestamp
    private ZonedDateTime createdAt;

    @UpdateTimestamp
    private ZonedDateTime updatedAt;

    protected Exercise() {
    }

    public static Exercise create(String name, MuscleGroup muscleGroup, String equipment, String instructions, String videoUrl) {
        throw new UnsupportedOperationException("B21, passo 1");
    }

    public void update(String name, MuscleGroup muscleGroup, String equipment, String instructions, String videoUrl) {
        throw new UnsupportedOperationException("B21, passo 2");
    }

    public void deactivate() {
        throw new UnsupportedOperationException("B21, passo 2");
    }

    public void activate() {
        throw new UnsupportedOperationException("B21, passo 2");
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public MuscleGroup getMuscleGroup() {
        return muscleGroup;
    }

    public String getEquipment() {
        return equipment;
    }

    public String getInstructions() {
        return instructions;
    }

    public String getVideoUrl() {
        return videoUrl;
    }

    public boolean isActive() {
        return active;
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }

    public ZonedDateTime getUpdatedAt() {
        return updatedAt;
    }
}
