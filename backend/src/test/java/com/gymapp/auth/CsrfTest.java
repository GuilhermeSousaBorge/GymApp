package com.gymapp.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.shared.domain.Email;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Proteção CSRF no padrão "double submit cookie" (ADR 004).
 *
 * Por que precisa: o navegador manda os cookies de auth sozinho, até numa requisição
 * disparada por OUTRO site. O XSRF-TOKEN é um cookie que o nosso JavaScript consegue
 * ler (não é HttpOnly) e reenviar no header X-XSRF-TOKEN. Um site malicioso não
 * consegue ler nossos cookies, então não tem como montar esse header.
 *
 * Regra: GET não precisa; POST/PUT/PATCH/DELETE precisam, inclusive o login.
 *
 * Aqui NÃO usamos o atalho .with(csrf()) dos outros testes: o fluxo é o de verdade,
 * pegando o cookie em GET /api/auth/csrf e devolvendo no header.
 *
 * Por que o @DirtiesContext: o .with(csrf()) dos outros testes troca, dentro do
 * filtro de CSRF (que é compartilhado pelo contexto em cache), o repositório real
 * por um de teste que não grava cookie. Se esta classe rodasse depois deles no
 * mesmo contexto, o XSRF-TOKEN nunca apareceria. BEFORE_CLASS garante um contexto limpo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
@DirtiesContext(classMode = ClassMode.BEFORE_CLASS)
class CsrfTest {

    private static final String PASSWORD = "senha-forte-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TokenService tokenService;

    // ------------------------------------------------------------------ obter o token

    @Test
    void getCsrfEntregaOCookieLegivelPeloJavascript() throws Exception {
        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists("XSRF-TOKEN"))
                // precisa ser legível pelo front, ao contrário dos cookies de auth
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false))
                .andExpect(cookie().path("XSRF-TOKEN", "/"));
    }

    // ------------------------------------------------------------------ fluxo de verdade

    @Test
    void loginComCookieEHeaderIguaisFunciona() throws Exception {
        savedActiveUser();
        Cookie xsrf = fetchCsrfCookie();

        mockMvc.perform(loginRequest()
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isOk());
    }

    @Test
    void loginSemTokenCsrfVolta403() throws Exception {
        savedActiveUser();

        mockMvc.perform(loginRequest())
                .andExpect(status().isForbidden());
    }

    @Test
    void cookieSemOHeaderVolta403() throws Exception {
        // é exatamente o que um site malicioso consegue: o navegador manda o cookie,
        // mas o atacante não sabe o valor para pôr no header
        savedActiveUser();
        Cookie xsrf = fetchCsrfCookie();

        mockMvc.perform(loginRequest().cookie(xsrf))
                .andExpect(status().isForbidden());
    }

    @Test
    void headerDiferenteDoCookieVolta403() throws Exception {
        savedActiveUser();
        Cookie xsrf = fetchCsrfCookie();

        mockMvc.perform(loginRequest()
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", "valor-inventado"))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutERefreshTambemExigemCsrf() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/auth/refresh"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getNaoPrecisaDeCsrf() throws Exception {
        User user = savedActiveUser();
        Cookie access = new Cookie("access_token", tokenService.createAccessToken(user));

        mockMvc.perform(get("/api/me").cookie(access))
                .andExpect(status().isOk());
    }

    // ------------------------------------------------------------------ apoio

    private Cookie fetchCsrfCookie() throws Exception {
        Cookie xsrf = mockMvc.perform(get("/api/auth/csrf"))
                .andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrf).isNotNull();
        return xsrf;
    }

    private MockHttpServletRequestBuilder loginRequest() {
        return post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "email": "ana@gymapp.com", "password": "%s" }
                        """.formatted(PASSWORD));
    }

    private User savedActiveUser() {
        User user = User.invite("Ana Souza", new Email("ana@gymapp.com"), Role.INSTRUCTOR);
        user.definePassword(passwordEncoder.encode(PASSWORD));
        return userRepository.save(user);
    }
}
