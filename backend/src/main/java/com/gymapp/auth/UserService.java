package com.gymapp.auth;

import com.gymapp.shared.error.NotFoundException;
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
}
