package com.gymapp.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.shared.domain.Email;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

import jakarta.servlet.http.Cookie;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * GET /api/me com a aplicação inteira: Spring Security lendo o JWT do cookie access_token.
 * @Transactional desfaz o que cada teste gravou no banco.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class MeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Test
    void semCookieVolta401() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void comCookieValidoDevolveOUsuarioLogado() throws Exception {
        User user = savedActiveUser();
        String token = tokenService.createAccessToken(user);

        mockMvc.perform(get("/api/me").cookie(new Cookie("access_token", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId().toString()))
                .andExpect(jsonPath("$.name").value("Ana Souza"))
                .andExpect(jsonPath("$.email").value("ana@gymapp.com"))
                .andExpect(jsonPath("$.role").value("INSTRUCTOR"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void tokenMalformadoVolta401() throws Exception {
        mockMvc.perform(get("/api/me").cookie(new Cookie("access_token", "isso-nao-e-um-jwt")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenVencidoVolta401() throws Exception {
        User user = savedActiveUser();
        Instant past = Instant.now().minus(30, ChronoUnit.MINUTES);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .claim("role", user.getRole().name())
                .issuedAt(past)
                .expiresAt(past.plus(15, ChronoUnit.MINUTES))
                .build();
        String expired = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        mockMvc.perform(get("/api/me").cookie(new Cookie("access_token", expired)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenAssinadoComOutroSegredoVolta401() throws Exception {
        User user = savedActiveUser();
        var otherKey = new SecretKeySpec(
                "outro-segredo-qualquer-com-mais-de-32-caracteres".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtEncoder attackerEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(otherKey));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .claim("role", "ADMIN")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plus(15, ChronoUnit.MINUTES))
                .build();
        String forged = attackerEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        mockMvc.perform(get("/api/me").cookie(new Cookie("access_token", forged)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void headerAuthorizationBearerEIgnorado() throws Exception {
        // a autenticação é só por cookie (ADR 004): o header não vale
        User user = savedActiveUser();
        String token = tokenService.createAccessToken(user);

        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    private User savedActiveUser() {
        User user = User.invite("Ana Souza", new Email("ana@gymapp.com"), Role.INSTRUCTOR);
        user.definePassword("{bcrypt}hash");
        return userRepository.save(user);
    }
}
