package com.gymapp.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Erros de segurança (401 e 403) no MESMO formato de todos os outros erros da API:
 * ProblemDetail (application/problem+json) com a propriedade "code" (ADR 005).
 *
 * Hoje o Spring Security devolve 401 e 403 com corpo vazio, porque esses erros
 * acontecem nos FILTROS, antes de chegar no controller. Por isso o
 * GlobalExceptionHandler (@RestControllerAdvice) nunca fica sabendo deles.
 * Quem trata erro nos filtros é:
 *
 *   - AuthenticationEntryPoint -> 401: "não sei quem você é" (sem login, token inválido ou vencido)
 *   - AccessDeniedHandler      -> 403: "sei quem você é, mas você não pode"
 *                                 (papel errado, ou POST sem o header de CSRF)
 *
 * Codes esperados:
 *   401                    -> UNAUTHORIZED
 *   403 por papel          -> ACCESS_DENIED
 *   403 por CSRF           -> INVALID_CSRF_TOKEN
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class SecurityErrorsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    // ------------------------------------------------------------------ 401

    @Test
    void semLoginVolta401ComoProblemDetail() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void tokenInvalidoTambemVolta401ComoProblemDetail() throws Exception {
        // Pegadinha: token presente mas inválido NÃO passa pelo entry point do
        // exceptionHandling, e sim pelo do oauth2ResourceServer. Os dois precisam do seu handler.
        mockMvc.perform(get("/api/me").cookie(new Cookie("access_token", "isso-nao-e-um-jwt")))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    // ------------------------------------------------------------------ 403

    @Test
    void papelSemPermissaoVolta403ComoProblemDetail() throws Exception {
        Cookie student = accessCookie(Role.STUDENT);

        mockMvc.perform(get("/api/users").cookie(student))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void postSemCsrfVolta403ComCodeProprio() throws Exception {
        // CSRF falhando também é um AccessDeniedException (CsrfException herda dela),
        // então cai no mesmo AccessDeniedHandler. O code diferente ajuda o front a saber o motivo.
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.code").value("INVALID_CSRF_TOKEN"));
    }

    // ------------------------------------------------------------------ apoio

    private Cookie accessCookie(Role role) {
        User user = User.invite("Fulano", new Email(role.name().toLowerCase() + "@gymapp.com"), role);
        return new Cookie("access_token", tokenService.createAccessToken(user));
    }
}
