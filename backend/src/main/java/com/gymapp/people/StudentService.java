package com.gymapp.people;

import com.gymapp.auth.*;
import com.gymapp.shared.api.PageResponse;
import com.gymapp.shared.domain.Cpf;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.error.InvalidDataException;
import com.gymapp.shared.error.NotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserService userService;
    private final ApplicationEventPublisher sender;

    public StudentService(StudentRepository studentRepository, UserService userService, ApplicationEventPublisher sender) {
        this.studentRepository = studentRepository;
        this.userService = userService;
        this.sender = sender;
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
    public StudentResponse get(UUID id, CurrentUser viewer){
        Student student;
        if(viewer.isAdmin()){
            student = studentRepository.findById(id).orElseThrow(() -> new NotFoundException("Estudante não encontrado", "STUDENT_NOT_FOUND"));
            UserResponse user = userService.getMe(student.getUserId());
            return StudentResponse.from(student, user);
        }
        student = studentRepository.findByIdAndInstructorId(id, viewer.id()).orElseThrow(() -> new NotFoundException("Estudante não encontrado", "STUDENT_NOT_FOUND"));
        UserResponse user = userService.getMe(student.getUserId());
        return StudentResponse.from(student, user);
    }

    /** Para outros módulos, que não têm um "viewer": quem chama já conferiu a permissão. */
    @Transactional(readOnly = true)
    public StudentResponse find(UUID id){
        Student student = studentRepository.findById(id).orElseThrow(() -> new NotFoundException("Estudante não encontrado", "STUDENT_NOT_FOUND"));
        return StudentResponse.from(student, userService.getMe(student.getUserId()));
    }

    /** O aluno de quem está logado. userId é o id do usuário (do token), e não o do aluno. */
    @Transactional(readOnly = true)
    public StudentResponse findByUser(UUID userId){
        Student student = studentRepository.findByUserId(userId).orElseThrow(() -> new NotFoundException("Estudante não encontrado", "STUDENT_NOT_FOUND"));
        return StudentResponse.from(student, userService.getMe(userId));
    }

    @Transactional(readOnly = true)
    public PageResponse<StudentSummaryResponse> list(CurrentUser viewer, String q, Pageable pageable){

        Page<StudentSummaryResponse> student;

        if(viewer.isAdmin()){
            student = studentRepository.search(q == null ? "" : q, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
            return PageResponse.from(student);
        }

        student = studentRepository.searchByInstructor(viewer.id(), q == null ? "" : q, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
        return PageResponse.from(student);
    }

    @Transactional
    public StudentResponse edit(UUID id, UpdateStudentRequest request){
       Student student = studentRepository.findById(id).orElseThrow(() -> new NotFoundException("Estudante não encontrado", "STUDENT_NOT_FOUND"));

        student.updateProfile(request.birthDate(), request.phone(), request.healthNotes());

        UserResponse user = userService.rename(student.getUserId(), request.name());

        return StudentResponse.from(student, user);
    }

    @Transactional
    public StudentResponse editInstructor(UUID id, UUID instructorId){
        Student student = studentRepository.findById(id).orElseThrow(() -> new NotFoundException("Estudante não encontrado", "STUDENT_NOT_FOUND"));

        if(instructorId != null && !userService.isAssignableInstructor(instructorId)) throw new InvalidDataException("Esse instrutor não pode ser atribuído", "INVALID_INSTRUCTOR");

        UserResponse user = userService.getMe(student.getUserId());

        student.assignInstructor(instructorId);
        return StudentResponse.from(student, user);
    }

    @Transactional
    public void deactivate(UUID id, UUID actorId){
        Student student = studentRepository.findById(id).orElseThrow(() -> new NotFoundException("Estudante não encontrado", "STUDENT_NOT_FOUND"));

        userService.deactivate(student.getUserId());
        sender.publishEvent(new StudentDeactivated(student.getId(), actorId));
    }

    @Transactional
    public void reactivate(UUID id){
        Student student = studentRepository.findById(id).orElseThrow(() -> new NotFoundException("Estudante não encontrado", "STUDENT_NOT_FOUND"));
        userService.reactivate(student.getUserId());
    }
}
