package com.gymapp.auth;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final boolean cookieSecure;
    private final Duration accessTtl;
    private final Duration refreshTtl;
    private final PasswordService passwordService;

    public AuthController(
            AuthService authService,
            @Value("${app.cookie.secure}") boolean cookieSecure,
            @Value("${app.jwt.access-ttl}") Duration accessTtl,
            @Value("${app.jwt.refresh-ttl}") Duration refreshTtl,
            PasswordService passwordService) {
        this.authService = authService;
        this.cookieSecure = cookieSecure;
        this.accessTtl = accessTtl;
        this.refreshTtl = refreshTtl;
        this.passwordService = passwordService;
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@RequestBody @Valid LoginRequest request){
       LoginResponse response =  authService.login(request);

        ResponseCookie access = cookie("access_token", response.accessToken(), "/", accessTtl);
        ResponseCookie refresh = cookie("refresh_token", response.refreshToken(), "/api/auth", refreshTtl);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, access.toString())
                .header(HttpHeaders.SET_COOKIE, refresh.toString())
                .body(response.user());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = "refresh_token", required = false) String refreshToken){
        authService.logout(refreshToken);

        ResponseCookie access = cookie("access_token", "", "/", Duration.ZERO);
        ResponseCookie refresh = cookie("refresh_token", "", "/api/auth", Duration.ZERO);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, access.toString())
                .header(HttpHeaders.SET_COOKIE,refresh.toString())
                .build();
    }

    @PostMapping("/refresh")
    public ResponseEntity<Void> refresh(@CookieValue(name = "refresh_token", required = false) String refreshToken){
        LoginResponse response = authService.refresh(refreshToken);

        ResponseCookie access = cookie("access_token", response.accessToken(), "/", accessTtl);
        ResponseCookie refresh = cookie("refresh_token", response.refreshToken(), "/api/auth", refreshTtl);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, access.toString())
                .header(HttpHeaders.SET_COOKIE,refresh.toString())
                .build();
    }

    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(CsrfToken csrfToken){
        csrfToken.getToken();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password/set")
    public ResponseEntity<Void> set(@Valid @RequestBody SetPasswordRequest request){
        passwordService.set(request.token(), request.password());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password/forgot")
    public ResponseEntity<Void> forgot(@Valid @RequestBody ForgotPasswordRequest request){
        passwordService.forgot(request.email());
        return ResponseEntity.accepted().build();
    }

    private ResponseCookie cookie(String name, String value, String path, Duration maxAge){

        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path(path)
                .maxAge(maxAge)
                .build();
    }
}
