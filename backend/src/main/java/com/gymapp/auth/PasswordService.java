package com.gymapp.auth;

import com.gymapp.shared.domain.Email;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.ZonedDateTime;

@Service
public class PasswordService {

    private final PasswordTokenRepository passwordTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher sender;
    private final RefreshTokenRepository refresh;
    private final Duration invite;
    private final Duration reset;

    public PasswordService(
            PasswordTokenRepository passwordTokenRepository,
            PasswordEncoder passwordEncoder,
            TokenService tokenService,
            UserRepository userRepository,
            ApplicationEventPublisher sender,
            RefreshTokenRepository refresh,
            @Value("${app.password-token.invite-ttl}") Duration invite,
            @Value("${app.password-token.reset-ttl}") Duration reset) {
        this.passwordTokenRepository = passwordTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.userRepository = userRepository;
        this.sender = sender;
        this.refresh = refresh;
        this.invite = invite;
        this.reset = reset;
    }

    @Transactional
    public void issue(User user, PasswordTokenPurpose purpose){

        passwordTokenRepository.findAllByUserIdAndUsedAtIsNull(user.getId()).forEach(PasswordToken::invalidate);

        String newToken = tokenService.newRawToken();
        Duration expiresAt = switch (purpose){
            case INVITE -> invite;
            case RESET -> reset;
        };
        passwordTokenRepository.save(PasswordToken.issue(user.getId(), tokenService.sha256(newToken), purpose, ZonedDateTime.now().plus(expiresAt)));
        sender.publishEvent(new PasswordTokenIssued(user.getName(), user.getEmail(), purpose, newToken));
    }

    @Transactional
    public void forgot(String email){
        userRepository.findByEmail(new Email(email)).filter(u -> u.getStatus() != UserStatus.INACTIVE).ifPresent(u -> issue(u, PasswordTokenPurpose.RESET));
    }

    @Transactional
    public void set(String rawToken, String password){
        PasswordToken token = passwordTokenRepository.findByTokenHash(tokenService.sha256(rawToken)).orElseThrow(InvalidPasswordTokenException::new);
        token.use();
        User user = userRepository.findById(token.getUserId()).orElseThrow(InvalidPasswordTokenException::new);
        user.definePassword(passwordEncoder.encode(password));
        refresh.findAllByUserIdAndRevokedAtIsNull(user.getId()).forEach(RefreshToken::revoke);
    }
}
