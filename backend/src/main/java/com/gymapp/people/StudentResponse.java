package com.gymapp.people;

import com.gymapp.auth.UserResponse;
import com.gymapp.auth.UserStatus;
import com.gymapp.shared.domain.Cpf;
import com.gymapp.shared.domain.Email;

import java.time.LocalDate;
import java.util.UUID;

public record StudentResponse(
        UUID id,
        UUID userId,
        UUID instructorId,
        String name,
        String email,
        String cpf,
        LocalDate birthDate,
        String phone,
        String healthNotes,
        UserStatus status
) {

    public static StudentResponse from(Student student, UserResponse user){
        return new StudentResponse(
                student.getId(),
                student.getUserId(),
                student.getInstructorId(),
                user.name(),
                user.email(),
                student.getCpf().formatted(),
                student.getBirthDate(),
                student.getPhone(),
                student.getHealthNotes(),
                user.status()
        );
    }
}
