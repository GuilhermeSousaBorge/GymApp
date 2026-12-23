package com.gymapp.people;

import com.gymapp.auth.Role;
import com.gymapp.auth.UserResponse;
import com.gymapp.auth.UserService;
import com.gymapp.shared.api.PageResponse;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.error.NotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Instrutor é um User com role INSTRUCTOR (não tem tabela própria).
 * Este service só orquestra: quem grava é o UserService (fronteira entre módulos).
 */
@Service
public class InstructorService {

    private final UserService userService;

    public InstructorService(UserService userService) {
        this.userService = userService;
    }

    @Transactional
    public UserResponse create(CreateInstructorRequest request){
        return userService.invite(request.name(), new Email(request.email()), Role.INSTRUCTOR);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(String q, Pageable pageable){
        // a query já ordena por nome; sem sort no Pageable para não ordenar duas vezes
        return userService.listByRole(Role.INSTRUCTOR, q, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
    }

    @Transactional
    public void deactivate(UUID id){
        userService.find(id)
                .filter(user -> user.role() == Role.INSTRUCTOR)
                .orElseThrow(() -> new NotFoundException("Instrutor não encontrado", "INSTRUCTOR_NOT_FOUND"));
        userService.deactivate(id);
    }
}
