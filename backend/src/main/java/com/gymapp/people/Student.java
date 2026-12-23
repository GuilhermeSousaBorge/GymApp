package com.gymapp.people;

import com.gymapp.shared.domain.Cpf;
import com.gymapp.shared.error.InvalidDataException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "students")
public class Student {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    private UUID instructorId;

    @Column(nullable = false, length = 11)
    @JdbcTypeCode(SqlTypes.CHAR)
    private Cpf cpf;

    private LocalDate birthDate;

    private String phone;

    private String healthNotes;

    @CreationTimestamp
    private ZonedDateTime createdAt;

    @UpdateTimestamp
    private ZonedDateTime updatedAt;

    protected Student(){}

    private Student(UUID userId, Cpf cpf, LocalDate birthDate, String phone, String healthNotes){
        if(birthDate != null && birthDate.isAfter(LocalDate.now())) throw new InvalidDataException("A data de nascimento não pode ser maior que o dia de hoje", "INVALID_BIRTH_DATE");
        if(userId == null) throw new InvalidDataException("Usuário invalido", "INVALID_USER_ID");
        if(cpf == null) throw new InvalidDataException("CPF invalido", "INVALID_CPF");

        this.id = UUID.randomUUID();
        this.userId = userId;
        this.instructorId = null;
        this.cpf = cpf;
        this.birthDate = birthDate;
        this.phone = phone == null || phone.isBlank() ? null : phone;
        this.healthNotes = healthNotes == null || healthNotes.isBlank() ? null : healthNotes;
    }

    public static Student register(UUID userId, Cpf cpf, LocalDate birthDate, String phone, String healthNotes){
        return new Student(userId,cpf, birthDate, phone, healthNotes);
    }

    public void updateProfile(LocalDate birthDate, String phone, String healthNotes){
        if(birthDate != null && birthDate.isAfter(LocalDate.now())) throw new InvalidDataException("A data de nascimento não pode ser maior que o dia de hoje", "INVALID_BIRTH_DATE");
        this.phone = phone == null || phone.isBlank() ? null : phone;
        this.healthNotes = healthNotes == null || healthNotes.isBlank() ? null : healthNotes;
        this.birthDate = birthDate;
    }

    public void assignInstructor(UUID instructorId){
        this.instructorId = instructorId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getInstructorId() {
        return instructorId;
    }

    public Cpf getCpf() {
        return cpf;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public String getPhone() {
        return phone;
    }

    public String getHealthNotes() {
        return healthNotes;
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }

    public ZonedDateTime getUpdatedAt() {
        return updatedAt;
    }
}
