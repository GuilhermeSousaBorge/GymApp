package com.gymapp.auth;

import com.gymapp.shared.api.PageResponse;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.error.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository repository;
    private final PasswordService passwordService;

    public UserService(UserRepository repository, PasswordService passwordService) {
        this.repository = repository;
        this.passwordService = passwordService;
    }

    @Transactional(readOnly = true)
    public UserResponse getMe(UUID userId){

        User user = repository.findById(userId).orElseThrow(() -> new NotFoundException("Usuário não encontrado", "USER_NOT_FOUND"));

        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(Pageable pageable){
        Page<User> user = repository.findAll(pageable);
        return PageResponse.from(user.map(UserResponse::from));
    }

    @Transactional
    public UserResponse invite(String name, Email email, Role role){
        if(repository.existsByEmail(email)) throw new EmailAlreadyInUseException("Esse email ja esta em uso");
        User user = User.invite(name, email, role);
        repository.save(user);
        passwordService.issue(user, PasswordTokenPurpose.INVITE);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse rename(UUID id, String name){
        User user = repository.findById(id).orElseThrow(() -> new NotFoundException("Usuário não encontrado", "USER_NOT_FOUND"));
        user.rename(name);
        return UserResponse.from(user);
    }

    @Transactional
    public void deactivate(UUID id){
        User user = repository.findById(id).orElseThrow(() -> new NotFoundException("Usuário não encontrado", "USER_NOT_FOUND"));
        user.deactivate();
    }

    @Transactional(readOnly = true)
    public boolean isAssignableInstructor(UUID userId){
        return repository.findById(userId)
                .map(user -> user.getRole() == Role.INSTRUCTOR && user.getStatus() != UserStatus.INACTIVE)
                .orElse(false);
    }

    /** Lista os usuários de um papel (ex.: instrutores), com busca por nome ou e-mail. */
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listByRole(Role role, String q, Pageable pageable){
        Page<User> users = repository.searchByRole(role, q == null ? "" : q.trim(), pageable);
        return PageResponse.from(users.map(UserResponse::from));
    }

    @Transactional
    public void reactivate(UUID userId){
        User user = repository.findById(userId).orElseThrow(() -> new NotFoundException("Usuário não encontrado", "USER_NOT_FOUND"));
        user.reactivate();
    }

    /** Busca sem lançar exceção: quem chama decide o que "não achou" significa. */
    @Transactional(readOnly = true)
    public Optional<UserResponse> find(UUID id){
        return repository.findById(id).map(UserResponse::from);
    }
}
