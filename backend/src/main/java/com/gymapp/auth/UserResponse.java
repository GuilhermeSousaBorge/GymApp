package com.gymapp.auth;

import java.util.UUID;

public record UserResponse(UUID id, String name, String email, Role role, UserStatus status) {

    public static UserResponse from(User user){
        return new UserResponse(user.getId(), user.getName(), user.getEmail().value(), user.getRole(), user.getStatus());
    }
}
