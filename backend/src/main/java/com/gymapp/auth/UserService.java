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
}
