package com.gymapp.auth;

import com.gymapp.shared.api.PageResponse;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.error.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = repository;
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
}
