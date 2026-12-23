package com.gymapp.people;

import com.gymapp.auth.Role;
import com.gymapp.auth.User;
import com.gymapp.auth.UserResponse;
import com.gymapp.auth.UserService;
import com.gymapp.shared.domain.Cpf;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserService userService;

    public StudentService(StudentRepository studentRepository, UserService userService) {
        this.studentRepository = studentRepository;
        this.userService = userService;
    }

    @Transactional
    public StudentResponse create(CreateStudentRequest studentRequest){
        Email email = new Email(studentRequest.email());
        Cpf cpf = new Cpf(studentRequest.cpf());

        if(studentRepository.existsByCpf(cpf)) throw new CpfAlreadyInUseException("O cpf já está em uso");

        UserResponse user = userService.invite(studentRequest.name(), email, Role.STUDENT);
        Student student = Student.register(user.id(),cpf,studentRequest.birthDate(), studentRequest.phone(),studentRequest.healthNotes());
        studentRepository.save(student);
        return StudentResponse.from(student, user);
    }

    @Transactional(readOnly = true)
    public StudentResponse get(UUID id){
        Student student = studentRepository.findById(id).orElseThrow(() -> new NotFoundException("Estudante não encontrado", "STUDENT_NOT_FOUND"));
        UserResponse user = userService.getMe(student.getUserId());

        return StudentResponse.from(student, user);
    }
}
