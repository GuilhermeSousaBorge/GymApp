package com.gymapp.auth;

public record LoginResponse(UserResponse user, String accessToken, String refreshToken) {
}
