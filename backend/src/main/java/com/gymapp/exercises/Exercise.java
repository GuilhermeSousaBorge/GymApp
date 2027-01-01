package com.gymapp.exercises;

import com.gymapp.shared.error.InvalidDataException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.ZonedDateTime;
import java.util.Locale;
import java.util.Objects;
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

    private Exercise(String name, MuscleGroup muscleGroup, String equipment, String instructions, String videoUrl){

        if(name == null || name.trim().isBlank()) throw new InvalidDataException("O nome do exercício não pode ser vazio", "INVALID_EXERCISE_NAME");
        if(name.trim().length() > 120) throw new InvalidDataException("O nome deve conter no maximo 120 caracteres", "INVALID_EXERCISE_NAME");
        if(muscleGroup == null) throw new InvalidDataException("O grupo muscular do exercício não pode ser vazio", "INVALID_MUSCLE_GROUP");
        String url = validateFields(videoUrl);
        if (url != null && !url.startsWith("https://")) throw new InvalidDataException("A url não é válida", "INVALID_VIDEO_URL");

        this.id = UUID.randomUUID();
        this.name = name.trim();
        this.muscleGroup = muscleGroup;
        this.equipment = validateFields(equipment);
        this.videoUrl = url;
        this.instructions = validateFields(instructions);
        this.active = true;
    }

    public static Exercise create(String name, MuscleGroup muscleGroup, String equipment, String instructions, String videoUrl) {
        return new Exercise(name, muscleGroup, equipment, instructions, videoUrl);
    }

    public void update(String name, MuscleGroup muscleGroup, String equipment, String instructions, String videoUrl) {
        if(name == null || name.trim().isBlank()) throw new InvalidDataException("O nome do exercício não pode ser vazio", "INVALID_EXERCISE_NAME");
        if(name.trim().length() > 120) throw new InvalidDataException("O nome deve conter no maximo 120 caracteres", "INVALID_EXERCISE_NAME");
        if(muscleGroup == null) throw new InvalidDataException("O grupo muscular do exercício não pode ser vazio", "INVALID_MUSCLE_GROUP");
        String url = validateFields(videoUrl);
        if (url != null && !url.startsWith("https://")) throw new InvalidDataException("A url não é válida", "INVALID_VIDEO_URL");

        this.name = name.trim();
        this.muscleGroup = muscleGroup;
        this.equipment = validateFields(equipment);
        this.videoUrl = url;
        this.instructions = validateFields(instructions);
    }

    public void deactivate() {
        if(this.active) this.active = false;
    }

    public void activate() {
        if(!this.active) this.active = true;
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

    private String validateFields(String field){
        return field != null && !field.trim().isBlank() ? field.trim() : null;
    }
}
