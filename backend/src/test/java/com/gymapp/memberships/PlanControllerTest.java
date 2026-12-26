package com.gymapp.memberships;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.TokenService;
import com.gymapp.auth.User;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.domain.Money;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * B14: planos (tudo só ADMIN).
 *
 * POST /api/plans                  { name, priceCents, periodMonths } → 201 + Location + PlanResponse
 * GET  /api/plans?active=          PageResponse<PlanResponse>, por nome; sem active vêm todos
 * GET  /api/plans/{id}             200 com PlanResponse
 * PUT  /api/plans/{id}             mesmo corpo do POST → 200 com PlanResponse
 * POST /api/plans/{id}/deactivate  204, idempotente
 * POST /api/plans/{id}/activate    204, idempotente
 *
 * PlanResponse: { id, name, priceCents, periodMonths, active }
 *
 * Erros: 400 VALIDATION_ERROR (campo ausente), INVALID_MONEY (negativo), INVALID_PLAN_PRICE (zero),
 *        INVALID_PLAN_PERIOD (fora de 1, 3, 12); 404 PLAN_NOT_FOUND.
 * Não existe DELETE: as matrículas do B15 vão apontar para o plano.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class PlanControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private PlanRepository planRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void startEmpty() {
        planRepository.deleteAll();
    }

    // ------------------------------------------------------------------ criar

    @Test
    void adminCriaPlano() throws Exception {
        mockMvc.perform(asAdmin(post("/api/plans"), """
                        { "name": "Trimestral", "priceCents": 27000, "periodMonths": 3 }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Trimestral"))
                .andExpect(jsonPath("$.priceCents").value(27000))
                .andExpect(jsonPath("$.periodMonths").value(3))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(header().string("Location", endsWith("/api/plans/" + onlyPlan().getId())));

        refresh();
        // um POST cria UM plano
        assertThat(planRepository.count()).isEqualTo(1);
        assertThat(onlyPlan().getPrice()).isEqualTo(new Money(27000));
    }

    @Test
    void camposAusentesVoltam400() throws Exception {
        mockMvc.perform(asAdmin(post("/api/plans"), "{ \"name\": \" \" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'priceCents')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'periodMonths')]").exists());
    }

    @Test
    void precoNegativoOuZeroVolta400() throws Exception {
        mockMvc.perform(asAdmin(post("/api/plans"), """
                        { "name": "Mensal", "priceCents": -100, "periodMonths": 1 }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_MONEY"));
        mockMvc.perform(asAdmin(post("/api/plans"), """
                        { "name": "Mensal", "priceCents": 0, "periodMonths": 1 }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PLAN_PRICE"));
    }

    @Test
    void periodoInvalidoVolta400() throws Exception {
        mockMvc.perform(asAdmin(post("/api/plans"), """
                        { "name": "Estranho", "priceCents": 10000, "periodMonths": 5 }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PLAN_PERIOD"));
    }

    // ------------------------------------------------------------------ consultar e listar

    @Test
    void consultaPeloId() throws Exception {
        Plan plan = save("Mensal", 9990, 1);

        mockMvc.perform(get("/api/plans/{id}", plan.getId()).cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(plan.getId().toString()))
                .andExpect(jsonPath("$.priceCents").value(9990));
    }

    @Test
    void listaTodosPorNome() throws Exception {
        save("Trimestral", 27000, 3);
        save("Anual", 99000, 12);
        saveInactive("Mensal antigo");

        mockMvc.perform(get("/api/plans").cookie(cookieOf(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name").value(contains("Anual", "Mensal antigo", "Trimestral")))
                .andExpect(jsonPath("$.content[*].active").value(contains(true, false, true)))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.size").value(20));
    }

    @Test
    void filtraPorAtivo() throws Exception {
        save("Trimestral", 27000, 3);
        saveInactive("Mensal antigo");

        mockMvc.perform(get("/api/plans").param("active", "true").cookie(cookieOf(Role.ADMIN)))
                .andExpect(jsonPath("$.content[*].name").value(contains("Trimestral")));
        mockMvc.perform(get("/api/plans").param("active", "false").cookie(cookieOf(Role.ADMIN)))
                .andExpect(jsonPath("$.content[*].name").value(contains("Mensal antigo")));
    }

    @Test
    void respeitaPageESize() throws Exception {
        save("Anual", 99000, 12);
        save("Mensal", 9990, 1);
        save("Trimestral", 27000, 3);

        mockMvc.perform(get("/api/plans").param("page", "1").param("size", "2").cookie(cookieOf(Role.ADMIN)))
                .andExpect(jsonPath("$.content[*].name").value(contains("Trimestral")))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    // ------------------------------------------------------------------ editar

    @Test
    void adminEditaPlano() throws Exception {
        Plan plan = save("Mensal", 9990, 1);

        mockMvc.perform(asAdmin(put("/api/plans/{id}", plan.getId()), """
                        { "name": "Mensal 2027", "priceCents": 10990, "periodMonths": 1 }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mensal 2027"))
                .andExpect(jsonPath("$.priceCents").value(10990));

        refresh();
        assertThat(onlyPlan().getPrice()).isEqualTo(new Money(10990));
    }

    @Test
    void editarComCamposAusentesVolta400() throws Exception {
        Plan plan = save("Mensal", 9990, 1);

        mockMvc.perform(asAdmin(put("/api/plans/{id}", plan.getId()), "{ \"name\": \"Mensal\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[?(@.field == 'priceCents')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'periodMonths')]").exists());
    }

    // ------------------------------------------------------------------ ativar e desativar

    @Test
    void desativaEAtivaDeNovo() throws Exception {
        Plan plan = save("Mensal", 9990, 1);

        // duas vezes cada um: repetir não é erro
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(action("deactivate", plan.getId())).andExpect(status().isNoContent());
        }
        refresh();
        assertThat(onlyPlan().isActive()).isFalse();

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(action("activate", plan.getId())).andExpect(status().isNoContent());
        }
        refresh();
        assertThat(onlyPlan().isActive()).isTrue();
    }

    @Test
    void planoInexistenteVolta404EmTudo() throws Exception {
        UUID id = UUID.randomUUID();
        MockHttpServletRequestBuilder[] requests = {
                get("/api/plans/{id}", id).cookie(cookieOf(Role.ADMIN)),
                asAdmin(put("/api/plans/{id}", id), "{ \"name\": \"X\", \"priceCents\": 100, \"periodMonths\": 1 }"),
                action("deactivate", id),
                action("activate", id)
        };
        for (MockHttpServletRequestBuilder request : requests) {
            mockMvc.perform(request)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PLAN_NOT_FOUND"));
        }
    }

    // ------------------------------------------------------------------ o banco também protege (V2)

    @Test
    void bancoRecusaPeriodoInvalido() {
        assertThatThrownBy(() -> insert(10000, 5)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void bancoRecusaPrecoZero() {
        assertThatThrownBy(() -> insert(0, 1)).isInstanceOf(DataIntegrityViolationException.class);
    }

    // ------------------------------------------------------------------ quem não pode

    @Test
    void instrutorEAlunoNaoMexemEmPlanos() throws Exception {
        Plan plan = save("Mensal", 9990, 1);

        for (Role role : new Role[] {Role.INSTRUCTOR, Role.STUDENT}) {
            mockMvc.perform(get("/api/plans").cookie(cookieOf(role))).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/plans/{id}", plan.getId()).cookie(cookieOf(role))).andExpect(status().isForbidden());
            mockMvc.perform(post("/api/plans").with(csrf()).cookie(cookieOf(role))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ \"name\": \"Hack\", \"priceCents\": 1, \"periodMonths\": 12 }"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/plans/{id}/deactivate", plan.getId()).with(csrf()).cookie(cookieOf(role)))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void semLoginVolta401() throws Exception {
        mockMvc.perform(get("/api/plans")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ apoio

    private Plan save(String name, long cents, int months) {
        return planRepository.save(Plan.create(name, new Money(cents), months));
    }

    private void saveInactive(String name) {
        Plan plan = Plan.create(name, new Money(7990), 1);
        plan.deactivate();
        planRepository.save(plan);
    }

    private Plan onlyPlan() {
        return planRepository.findAll().getFirst();
    }

    /** grava direto na tabela, sem passar pela entidade */
    private void insert(long cents, int months) {
        jdbcTemplate.update("insert into plans (id, name, price_cents, period_months, active) values (?, ?, ?, ?, true)",
                UUID.randomUUID(), "Direto no banco", cents, months);
    }

    private MockHttpServletRequestBuilder action(String name, UUID id) {
        return post("/api/plans/{id}/" + name, id).with(csrf()).cookie(cookieOf(Role.ADMIN));
    }

    private MockHttpServletRequestBuilder asAdmin(MockHttpServletRequestBuilder request, String body) {
        return request.with(csrf()).cookie(cookieOf(Role.ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content(body);
    }

    /** grava o que está pendente e esquece o cache do JPA: a próxima leitura vem do banco */
    private void refresh() {
        entityManager.flush();
        entityManager.clear();
    }

    private Cookie cookieOf(Role role) {
        User user = User.invite("Logado", new Email("logado-" + role.name().toLowerCase() + "@gymapp.com"), role);
        return new Cookie("access_token", tokenService.createAccessToken(user));
    }
}
