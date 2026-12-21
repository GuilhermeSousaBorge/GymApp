package com.gymapp.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.shared.domain.Email;

import jakarta.servlet.http.Cookie;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * POST /api/auth/login e POST /api/auth/logout.
 * Os tokens vão só em cookies HttpOnly (ADR 004); o corpo do login devolve o usuário.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class AuthControllerTest {

    private static final String PASSWORD = "senha-forte-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // ------------------------------------------------------------------ login

    @Test
    void loginCorretoGravaOsDoisCookiesEDevolveOUsuario() throws Exception {
        savedActiveUser("ana@gymapp.com");

        mockMvc.perform(login("ana@gymapp.com", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@gymapp.com"))
                .andExpect(jsonPath("$.role").value("INSTRUCTOR"))
                // access token: vale para a API inteira, 15 minutos
                .andExpect(cookie().exists("access_token"))
                .andExpect(cookie().httpOnly("access_token", true))
                .andExpect(cookie().path("access_token", "/"))
                .andExpect(cookie().maxAge("access_token", 15 * 60))
                .andExpect(cookie().sameSite("access_token", "Lax"))
                // refresh token: só é enviado para /api/auth, 30 dias
                .andExpect(cookie().exists("refresh_token"))
                .andExpect(cookie().httpOnly("refresh_token", true))
                .andExpect(cookie().path("refresh_token", "/api/auth"))
                .andExpect(cookie().maxAge("refresh_token", 30 * 24 * 60 * 60))
                .andExpect(cookie().sameSite("refresh_token", "Lax"));
    }

    @Test
    void emailComMaiusculasTambemEntra() throws Exception {
        savedActiveUser("ana@gymapp.com");

        mockMvc.perform(login("ANA@GymApp.com", PASSWORD))
                .andExpect(status().isOk());
    }

    @Test
    void accessTokenDoLoginFuncionaNoMe() throws Exception {
        savedActiveUser("ana@gymapp.com");

        MvcResult result = mockMvc.perform(login("ana@gymapp.com", PASSWORD)).andReturn();
        Cookie accessToken = result.getResponse().getCookie("access_token");

        mockMvc.perform(get("/api/me").cookie(accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@gymapp.com"));
    }

    @Test
    void refreshTokenFicaSalvoNoBancoSoComoHash() throws Exception {
        User user = savedActiveUser("ana@gymapp.com");

        MvcResult result = mockMvc.perform(login("ana@gymapp.com", PASSWORD)).andReturn();
        String rawToken = result.getResponse().getCookie("refresh_token").getValue();

        List<RefreshToken> tokens = refreshTokenRepository.findAll();
        assertThat(tokens).hasSize(1);
        RefreshToken saved = tokens.get(0);
        assertThat(saved.getUserId()).isEqualTo(user.getId());
        assertThat(saved.getTokenHash()).isEqualTo(sha256Hex(rawToken)).isNotEqualTo(rawToken);
        assertThat(saved.getRevokedAt()).isNull();
        assertThat(saved.getExpiresAt()).isNotNull();
    }

    @Test
    void senhaErradaVolta401SemCookies() throws Exception {
        savedActiveUser("ana@gymapp.com");

        mockMvc.perform(login("ana@gymapp.com", "senha-errada"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }

    @Test
    void emailInexistenteDaAMesmaRespostaQueSenhaErrada() throws Exception {
        // mesma resposta nos dois casos: quem tenta adivinhar não descobre quais e-mails existem
        savedActiveUser("ana@gymapp.com");

        String wrongPassword = mockMvc.perform(login("ana@gymapp.com", "senha-errada"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String unknownEmail = mockMvc.perform(login("ninguem@gymapp.com", "senha-errada"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(unknownEmail).isEqualTo(wrongPassword);
    }

    @Test
    void usuarioConvidadoSemSenhaNaoEntra() throws Exception {
        userRepository.save(User.invite("Bia", new Email("bia@gymapp.com"), Role.STUDENT));

        mockMvc.perform(login("bia@gymapp.com", PASSWORD))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void usuarioInativoNaoEntra() throws Exception {
        User user = savedActiveUser("ana@gymapp.com");
        user.deactivate();
        userRepository.save(user);

        mockMvc.perform(login("ana@gymapp.com", PASSWORD))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void corpoInvalidoVolta400ComErrosPorCampo() throws Exception {
        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "", "password": "" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    // ------------------------------------------------------------------ logout

    @Test
    void logoutRevogaORefreshEApagaOsCookies() throws Exception {
        savedActiveUser("ana@gymapp.com");
        MvcResult result = mockMvc.perform(login("ana@gymapp.com", PASSWORD)).andReturn();
        Cookie refreshToken = result.getResponse().getCookie("refresh_token");

        mockMvc.perform(post("/api/auth/logout").with(csrf()).cookie(refreshToken))
                .andExpect(status().isNoContent())
                // Max-Age=0 manda o navegador apagar o cookie
                .andExpect(cookie().maxAge("access_token", 0))
                .andExpect(cookie().path("access_token", "/"))
                .andExpect(cookie().maxAge("refresh_token", 0))
                .andExpect(cookie().path("refresh_token", "/api/auth"));

        assertThat(refreshTokenRepository.findAll())
                .singleElement()
                .satisfies(token -> assertThat(token.getRevokedAt()).isNotNull());
    }

    @Test
    void logoutSemCookieTambemResponde204() throws Exception {
        // sair sem estar logado não é erro: o resultado final é o mesmo
        mockMvc.perform(post("/api/auth/logout").with(csrf()))
                .andExpect(status().isNoContent());
    }

    // ------------------------------------------------------------------ apoio

    private org.springframework.test.web.servlet.RequestBuilder login(String email, String password) {
        return post("/api/auth/login").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "email": "%s", "password": "%s" }
                        """.formatted(email, password));
    }

    private User savedActiveUser(String email) {
        User user = User.invite("Ana Souza", new Email(email), Role.INSTRUCTOR);
        user.definePassword(passwordEncoder.encode(PASSWORD));
        return userRepository.save(user);
    }

    private static String sha256Hex(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
}
