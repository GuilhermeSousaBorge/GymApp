package com.gymapp.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.gymapp.shared.domain.Email;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * O TokenService gera o access token (JWT assinado com HS256).
 * O teste monta encoder e decoder com o mesmo segredo, sem subir o Spring.
 * (Token vencido é testado no MeControllerTest.)
 */
class TokenServiceTest {

    private static final String SECRET = "segredo-de-teste-com-mais-de-32-caracteres-123";

    private final SecretKey key = new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    private final JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
    private final JwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();

    private final User user = activeUser(Role.INSTRUCTOR);

    @Test
    void tokenTemOIdDoUsuarioNoSubject() {
        String token = new TokenService(encoder, Duration.ofMinutes(15)).createAccessToken(user);

        Jwt jwt = decoder.decode(token);

        assertThat(jwt.getSubject()).isEqualTo(user.getId().toString());
    }

    @Test
    void tokenTemOPapelNoClaimRole() {
        String token = new TokenService(encoder, Duration.ofMinutes(15)).createAccessToken(user);

        Jwt jwt = decoder.decode(token);

        assertThat(jwt.getClaimAsString("role")).isEqualTo("INSTRUCTOR");
    }

    @Test
    void tokenExpiraNoTempoConfigurado() {
        String token = new TokenService(encoder, Duration.ofMinutes(15)).createAccessToken(user);

        Jwt jwt = decoder.decode(token);

        assertThat(jwt.getIssuedAt()).isNotNull();
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
    }

    @Test
    void tokenNaoCarregaDadosSensiveis() {
        String token = new TokenService(encoder, Duration.ofMinutes(15)).createAccessToken(user);

        Jwt jwt = decoder.decode(token);

        // o JWT só é assinado, não criptografado: qualquer um consegue ler o conteúdo
        assertThat(jwt.getClaims()).doesNotContainKeys("email", "passwordHash", "password");
    }

    private static User activeUser(Role role) {
        User user = User.invite("Ana Souza", new Email("ana@gymapp.com"), role);
        user.definePassword("{bcrypt}hash");
        return user;
    }
}
