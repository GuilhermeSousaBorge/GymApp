package com.gymapp.auth;

import com.gymapp.shared.domain.Email;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.ZonedDateTime;

@Service
public class AuthService {

    private final RefreshTokenRepository repository;
    private final UserRepository userRepository;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final Duration refreshTtl;

    public AuthService(RefreshTokenRepository repository, UserRepository userRepository, TokenService tokenService, PasswordEncoder passwordEncoder, @Value("${app.jwt.refresh-ttl}") Duration refreshTtl) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
        this.refreshTtl = refreshTtl;
    }

    @Transactional
    public LoginResponse login(LoginRequest loginRequest){

        User user = userRepository.findByEmail(new Email(loginRequest.email()))
                .orElseThrow(() -> new InvalidCredentialsException("Credenciais inválidas"));
        if(!user.isActive()) throw new InvalidCredentialsException("Credenciais inválidas");
        if(!passwordEncoder.matches(loginRequest.password(), user.getPasswordHash())) throw new InvalidCredentialsException("Credenciais inválidas");

        String accessToken = tokenService.createAccessToken(user);
        String rawToken = tokenService.newRawToken();

        RefreshToken refreshToken = RefreshToken.issue(user.getId(), tokenService.sha256(rawToken), ZonedDateTime.now().plus(refreshTtl));

        repository.save(refreshToken);

        return new LoginResponse(UserResponse.from(user), accessToken,rawToken);
    }

    @Transactional
    public void logout(String token){
        if(token == null) return;
        String tokenHash = tokenService.sha256(token);

        repository.findByTokenHash(tokenHash).ifPresent(RefreshToken::revoke);
    }

    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public LoginResponse refresh(String rawToken){
        if(rawToken == null) throw new InvalidRefreshTokenException();

        RefreshToken token = repository.findByTokenHash(tokenService.sha256(rawToken)).orElseThrow(InvalidRefreshTokenException::new);

        if(token.isRevoked()){
            repository.findAllByFamilyId(token.getFamilyId()).forEach(RefreshToken::revoke);
            throw new InvalidRefreshTokenException();
        }

        if(token.isExpired()) throw new InvalidRefreshTokenException();

        User user = userRepository.findById(token.getUserId())
                .filter(User::isActive)
                .orElseThrow(InvalidRefreshTokenException::new);

        String accessToken = tokenService.createAccessToken(user);
        String newRawToken = tokenService.newRawToken();

        repository.save( token.rotate(tokenService.sha256(newRawToken), ZonedDateTime.now().plus(refreshTtl)));

        return new LoginResponse(UserResponse.from(user), accessToken, newRawToken);
    }
}
