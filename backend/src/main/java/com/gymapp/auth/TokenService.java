package com.gymapp.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;


@Service
public class TokenService {

    private final Duration accessDuration;
    private final JwtEncoder jwtEncoder;

    private static final SecureRandom RANDOM = new SecureRandom();

    public TokenService(JwtEncoder jwtEncoder,
                        @Value("${app.jwt.access-ttl}") Duration accessDuration) {
        this.accessDuration = accessDuration;
        this.jwtEncoder = jwtEncoder;
    }

    public String createAccessToken(User user){

        Instant now = Instant.now();


        JwtClaimsSet claimsSet = JwtClaimsSet.builder()
                .issuer("gymapp")
                .issuedAt(now)
                .expiresAt(now.plus(accessDuration))
                .subject(user.getId().toString())
                .claim("role", user.getRole().name())
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claimsSet)).getTokenValue();
    }

    // 32 bytes aleatórios (256 bits): impossível de adivinhar.
    // Base64 URL-safe para virar texto que cabe num cookie.
    public String newRawToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // SHA-256 em hex = sempre 64 caracteres, por isso o CHAR(64).
    // Se o banco vazar, o atacante só vê hashes, que não servem de cookie.
    public String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // SHA-256 sempre existe na JVM
        }
    }
}
