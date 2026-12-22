package com.gymapp.auth;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.shared.domain.Email;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * GET /api/users: lista de usuários, SÓ para ADMIN (é a tela "Usuários" do menu do F3).
 *
 * Contrato:
 * - @PreAuthorize("hasRole('ADMIN')") no método (precisa de @EnableMethodSecurity no SecurityConfig)
 * - devolve PageResponse<UserResponse> (ADR 005): content, page, size, totalElements, totalPages
 * - padrão: página 0, 20 itens, ordenado por nome (A→Z)
 * - aceita ?page= e ?size=; size acima de 100 vira 100
 *
 * Os tokens são de verdade (TokenService), então o teste também prova que o claim
 * "role" vira ROLE_xxx e que o hasRole funciona com ele.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @BeforeEach
    void startWithEmptyTable() {
        // dentro da transação do teste: o rollback desfaz no final
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    // ------------------------------------------------------------------ quem pode

    @Test
    void semLoginVolta401() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentVolta403() throws Exception {
        mockMvc.perform(get("/api/users").cookie(accessCookie(Role.STUDENT)))
                .andExpect(status().isForbidden());
    }

    @Test
    void instructorVolta403() throws Exception {
        mockMvc.perform(get("/api/users").cookie(accessCookie(Role.INSTRUCTOR)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminVolta200() throws Exception {
        mockMvc.perform(get("/api/users").cookie(accessCookie(Role.ADMIN)))
                .andExpect(status().isOk());
    }

    // ------------------------------------------------------------------ o que volta

    @Test
    void devolvePageResponseOrdenadoPorNome() throws Exception {
        save("Carla Lima", "carla@gymapp.com", Role.STUDENT);
        save("Ana Souza", "ana@gymapp.com", Role.INSTRUCTOR);
        save("Bruno Reis", "bruno@gymapp.com", Role.ADMIN);

        mockMvc.perform(get("/api/users").cookie(accessCookie(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name").value(contains("Ana Souza", "Bruno Reis", "Carla Lima")))
                .andExpect(jsonPath("$.content[0].email").value("ana@gymapp.com"))
                .andExpect(jsonPath("$.content[0].role").value("INSTRUCTOR"))
                .andExpect(jsonPath("$.content[0].id").isNotEmpty())
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void respeitaPageESize() throws Exception {
        save("Carla Lima", "carla@gymapp.com", Role.STUDENT);
        save("Ana Souza", "ana@gymapp.com", Role.INSTRUCTOR);
        save("Bruno Reis", "bruno@gymapp.com", Role.ADMIN);

        mockMvc.perform(get("/api/users").param("page", "1").param("size", "2").cookie(accessCookie(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name").value(contains("Carla Lima")))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void sizeAcimaDe100ViraCem() throws Exception {
        mockMvc.perform(get("/api/users").param("size", "500").cookie(accessCookie(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    // ------------------------------------------------------------------ apoio

    private Cookie accessCookie(Role role) {
        // não precisa estar no banco: o token só carrega id e papel
        User user = User.invite("Logado", new Email("logado-" + role.name().toLowerCase() + "@gymapp.com"), role);
        return new Cookie("access_token", tokenService.createAccessToken(user));
    }

    private void save(String name, String email, Role role) {
        userRepository.save(User.invite(name, new Email(email), role));
    }
}
