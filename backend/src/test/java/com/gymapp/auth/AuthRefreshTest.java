package com.gymapp.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.shared.domain.Email;

import jakarta.servlet.http.Cookie;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * POST /api/auth/refresh: troca o refresh token por um novo (rotação).
 *
 * Reuso de um token já trocado = sinal de roubo: a família inteira é revogada,
 * derrubando tanto o ladrão quanto o dono (que precisa logar de novo).
 *
 * ATENÇÃO: esta classe NÃO é @Transactional, de propósito. Cada requisição faz
 * commit de verdade no banco, como em produção. Assim, se a revogação da família
 * for desfeita pelo rollback da exceção, o teste de reuso pega.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class AuthRefreshTest {

    private static final String PASSWORD = "senha-forte-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtEncoder jwtEncoder;

    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    // ------------------------------------------------------------------ caminho feliz

    @Test
    void refreshValidoDevolveDoisCookiesNovos() throws Exception {
        savedActiveUser("ana@gymapp.com");
        Cookie oldRefresh = loginAndGetRefreshCookie("ana@gymapp.com");

        MvcResult result = mockMvc.perform(refresh(oldRefresh))
                .andExpect(status().isNoContent())
                .andExpect(cookie().httpOnly("access_token", true))
                .andExpect(cookie().path("access_token", "/"))
                .andExpect(cookie().maxAge("access_token", 15 * 60))
                .andExpect(cookie().httpOnly("refresh_token", true))
                .andExpect(cookie().path("refresh_token", "/api/auth"))
                .andExpect(cookie().maxAge("refresh_token", 30 * 24 * 60 * 60))
                .andReturn();

        String newRefresh = result.getResponse().getCookie("refresh_token").getValue();
        assertThat(newRefresh).isNotBlank().isNotEqualTo(oldRefresh.getValue());
    }

    @Test
    void oAntigoFicaRevogadoEONovoEntraNaMesmaFamilia() throws Exception {
        savedActiveUser("ana@gymapp.com");
        Cookie oldRefresh = loginAndGetRefreshCookie("ana@gymapp.com");

        Cookie newRefresh = mockMvc.perform(refresh(oldRefresh))
                .andReturn().getResponse().getCookie("refresh_token");

        RefreshToken old = findByRaw(oldRefresh.getValue());
        RefreshToken current = findByRaw(newRefresh.getValue());
        assertThat(old.getRevokedAt()).isNotNull();
        assertThat(current.getRevokedAt()).isNull();
        assertThat(current.getFamilyId()).isEqualTo(old.getFamilyId());
    }

    @Test
    void oNovoAccessTokenFuncionaNoMe() throws Exception {
        savedActiveUser("ana@gymapp.com");
        Cookie oldRefresh = loginAndGetRefreshCookie("ana@gymapp.com");

        Cookie newAccess = mockMvc.perform(refresh(oldRefresh))
                .andReturn().getResponse().getCookie("access_token");

        mockMvc.perform(get("/api/me").cookie(newAccess))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@gymapp.com"));
    }

    @Test
    void funcionaMesmoComOAccessTokenVencidoNoCookie() throws Exception {
        // é justamente para isso que o refresh existe: o navegador manda os dois
        // cookies, e o access vencido não pode barrar a requisição antes do controller
        User user = savedActiveUser("ana@gymapp.com");
        Cookie oldRefresh = loginAndGetRefreshCookie("ana@gymapp.com");

        mockMvc.perform(refresh(oldRefresh).cookie(expiredAccessToken(user)))
                .andExpect(status().isNoContent());
    }

    @Test
    void renovarEmSequenciaFunciona() throws Exception {
        savedActiveUser("ana@gymapp.com");
        Cookie first = loginAndGetRefreshCookie("ana@gymapp.com");

        Cookie second = mockMvc.perform(refresh(first))
                .andExpect(status().isNoContent())
                .andReturn().getResponse().getCookie("refresh_token");
        mockMvc.perform(refresh(second))
                .andExpect(status().isNoContent());
    }

    // ------------------------------------------------------------------ recusas

    @Test
    void semCookieVolta401() throws Exception {
        mockMvc.perform(post("/api/auth/refresh").with(csrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void tokenDesconhecidoVolta401() throws Exception {
        mockMvc.perform(refresh(new Cookie("refresh_token", "token-que-nunca-existiu")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void tokenVencidoVolta401() throws Exception {
        User user = savedActiveUser("ana@gymapp.com");
        String raw = "token-vencido-de-teste";
        refreshTokenRepository.save(
                RefreshToken.issue(user.getId(), sha256Hex(raw), ZonedDateTime.now().minusMinutes(1)));

        mockMvc.perform(refresh(new Cookie("refresh_token", raw)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void tokenDeQuemJaFezLogoutNaoServeMais() throws Exception {
        savedActiveUser("ana@gymapp.com");
        Cookie refresh = loginAndGetRefreshCookie("ana@gymapp.com");
        mockMvc.perform(post("/api/auth/logout").with(csrf()).cookie(refresh));

        mockMvc.perform(refresh(refresh))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void usuarioDesativadoDepoisDoLoginNaoRenova() throws Exception {
        User user = savedActiveUser("ana@gymapp.com");
        Cookie refresh = loginAndGetRefreshCookie("ana@gymapp.com");
        User reloaded = userRepository.findById(user.getId()).orElseThrow();
        reloaded.deactivate();
        userRepository.save(reloaded);

        mockMvc.perform(refresh(refresh))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    // ------------------------------------------------------------------ detecção de reuso

    @Test
    void reusarUmTokenJaTrocadoRevogaAFamiliaInteira() throws Exception {
        savedActiveUser("ana@gymapp.com");
        Cookie first = loginAndGetRefreshCookie("ana@gymapp.com");
        Cookie second = mockMvc.perform(refresh(first))
                .andReturn().getResponse().getCookie("refresh_token");

        // alguém (o ladrão ou o dono) tenta usar o primeiro de novo
        mockMvc.perform(refresh(first))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));

        // o segundo, que era válido, também morreu
        assertThat(findByRaw(second.getValue()).getRevokedAt()).isNotNull();
        mockMvc.perform(refresh(second))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reusoNumaFamiliaNaoDerrubaOutroDispositivo() throws Exception {
        savedActiveUser("ana@gymapp.com");
        Cookie phone = loginAndGetRefreshCookie("ana@gymapp.com");
        Cookie laptop = loginAndGetRefreshCookie("ana@gymapp.com");
        mockMvc.perform(refresh(phone));

        mockMvc.perform(refresh(phone)) // reuso no celular
                .andExpect(status().isUnauthorized());

        mockMvc.perform(refresh(laptop)) // o notebook é outra família e segue logado
                .andExpect(status().isNoContent());
    }

    // ------------------------------------------------------------------ apoio

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder refresh(Cookie refreshToken) {
        return post("/api/auth/refresh").with(csrf()).cookie(refreshToken);
    }

    private Cookie loginAndGetRefreshCookie(String email) throws Exception {
        return mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "password": "%s" }
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("refresh_token");
    }

    private User savedActiveUser(String email) {
        User user = User.invite("Ana Souza", new Email(email), Role.INSTRUCTOR);
        user.definePassword(passwordEncoder.encode(PASSWORD));
        return userRepository.save(user);
    }

    private RefreshToken findByRaw(String raw) throws Exception {
        String hash = sha256Hex(raw);
        List<RefreshToken> matches = refreshTokenRepository.findAll().stream()
                .filter(token -> token.getTokenHash().equals(hash))
                .toList();
        assertThat(matches).hasSize(1);
        return matches.get(0);
    }

    private Cookie expiredAccessToken(User user) {
        Instant past = Instant.now().minus(30, ChronoUnit.MINUTES);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .claim("role", user.getRole().name())
                .issuedAt(past)
                .expiresAt(past.plus(15, ChronoUnit.MINUTES))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new Cookie("access_token", token);
    }

    private static String sha256Hex(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
}
