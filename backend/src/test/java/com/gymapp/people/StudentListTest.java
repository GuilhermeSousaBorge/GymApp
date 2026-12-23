package com.gymapp.people;

import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.RefreshTokenRepository;
import com.gymapp.auth.Role;
import com.gymapp.auth.TokenService;
import com.gymapp.auth.User;
import com.gymapp.auth.UserRepository;
import com.gymapp.shared.domain.Email;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * B11 parte 2: listar alunos, e o instrutor só enxerga os alunos dele.
 *
 * GET /api/students?q=&page=&size=   (ADMIN e INSTRUCTOR; STUDENT 403)
 *   - devolve PageResponse<StudentSummaryResponse>, ordenado por nome (A→Z), 20 por página
 *   - StudentSummaryResponse: { id, name, email, cpf (formatado), instructorId }
 *     (resumo: sem nascimento, telefone nem observações de saúde)
 *   - ?q= filtra por parte do NOME ou do E-MAIL, sem diferenciar maiúsculas
 *   - ADMIN vê todos; INSTRUCTOR vê só os alunos com instructor_id = id dele
 *
 * GET /api/students/{id}   (agora ADMIN e INSTRUCTOR)
 *   - INSTRUCTOR só abre aluno dele; aluno de outro instrutor volta 404 STUDENT_NOT_FOUND
 *     (404 e não 403: assim ninguém descobre que aquele id existe)
 *
 * Quem é o usuário logado vem do JWT (@AuthenticationPrincipal Jwt): "sub" é o id e "role" o papel.
 *
 * Atribuir instrutor a um aluno é da parte 3. Aqui o teste grava direto no banco com JdbcTemplate.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class StudentListTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    private User carlos;   // instrutor
    private User denise;   // outra instrutora

    @BeforeEach
    void setUp() throws Exception {
        studentRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();

        carlos = userRepository.save(User.invite("Carlos Instrutor", new Email("carlos@gymapp.com"), Role.INSTRUCTOR));
        denise = userRepository.save(User.invite("Denise Instrutora", new Email("denise@gymapp.com"), Role.INSTRUCTOR));

        UUID maria = create("Maria Oliveira", "maria@gymapp.com", "529.982.247-25");
        UUID bruno = create("Bruno Reis", "bruno@outlook.com", "111.444.777-35");
        UUID marcos = create("Marcos Lima", "marcos@gymapp.com", "390.533.447-05");
        create("Ana Souza", "ana@gymapp.com", "048.054.090-02");

        assign(maria, carlos);
        assign(bruno, carlos);
        assign(marcos, denise);
        // Ana fica sem instrutor

        // o JdbcTemplate mexeu no banco "por fora" do JPA: limpa o cache do JPA
        // para as próximas leituras virem do banco
        entityManager.clear();
    }

    // ------------------------------------------------------------------ admin

    @Test
    void adminListaTodosOrdenadosPorNome() throws Exception {
        mockMvc.perform(get("/api/students").cookie(adminCookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name")
                        .value(contains("Ana Souza", "Bruno Reis", "Marcos Lima", "Maria Oliveira")))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void itemDaListaEUmResumo() throws Exception {
        mockMvc.perform(get("/api/students").cookie(adminCookie()))
                .andExpect(jsonPath("$.content[3].name").value("Maria Oliveira"))
                .andExpect(jsonPath("$.content[3].email").value("maria@gymapp.com"))
                .andExpect(jsonPath("$.content[3].cpf").value("529.982.247-25"))
                .andExpect(jsonPath("$.content[3].instructorId").value(carlos.getId().toString()))
                .andExpect(jsonPath("$.content[3].id").isNotEmpty())
                .andExpect(jsonPath("$.content[3].healthNotes").doesNotExist())
                .andExpect(jsonPath("$.content[3].birthDate").doesNotExist())
                .andExpect(jsonPath("$.content[3].phone").doesNotExist());
    }

    @Test
    void respeitaPageESize() throws Exception {
        mockMvc.perform(get("/api/students").param("page", "1").param("size", "3").cookie(adminCookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name").value(contains("Maria Oliveira")))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(3))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void buscaPorParteDoNomeSemDiferenciarMaiusculas() throws Exception {
        mockMvc.perform(get("/api/students").param("q", "MAR").cookie(adminCookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name").value(contains("Marcos Lima", "Maria Oliveira")))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void buscaPorParteDoEmail() throws Exception {
        mockMvc.perform(get("/api/students").param("q", "outlook").cookie(adminCookie()))
                .andExpect(jsonPath("$.content[*].name").value(contains("Bruno Reis")));
    }

    @Test
    void buscaSemResultadoDevolvePaginaVazia() throws Exception {
        mockMvc.perform(get("/api/students").param("q", "zzz").cookie(adminCookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    // ------------------------------------------------------------------ instrutor

    @Test
    void instrutorVeSoOsAlunosDele() throws Exception {
        mockMvc.perform(get("/api/students").cookie(cookieOf(carlos)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name").value(contains("Bruno Reis", "Maria Oliveira")))
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/students").cookie(cookieOf(denise)))
                .andExpect(jsonPath("$.content[*].name").value(contains("Marcos Lima")));
    }

    @Test
    void buscaDoInstrutorTambemFicaSoNosAlunosDele() throws Exception {
        // "Mar" acha Maria e Marcos, mas Marcos é da Denise
        mockMvc.perform(get("/api/students").param("q", "mar").cookie(cookieOf(carlos)))
                .andExpect(jsonPath("$.content[*].name").value(contains("Maria Oliveira")))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void instrutorAbreFichaDeAlunoDele() throws Exception {
        UUID maria = idOf("maria@gymapp.com");

        mockMvc.perform(get("/api/students/{id}", maria).cookie(cookieOf(carlos)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Maria Oliveira"));
    }

    @Test
    void instrutorNaoAbreFichaDeAlunoDeOutroInstrutor() throws Exception {
        UUID marcos = idOf("marcos@gymapp.com");

        mockMvc.perform(get("/api/students/{id}", marcos).cookie(cookieOf(carlos)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
    }

    @Test
    void instrutorNaoAbreFichaDeAlunoSemInstrutor() throws Exception {
        UUID ana = idOf("ana@gymapp.com");

        mockMvc.perform(get("/api/students/{id}", ana).cookie(cookieOf(carlos)))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ quem não pode

    @Test
    void alunoNaoLista() throws Exception {
        User student = User.invite("Aluno", new Email("aluno-logado@gymapp.com"), Role.STUDENT);
        mockMvc.perform(get("/api/students").cookie(cookieOf(student)))
                .andExpect(status().isForbidden());
    }

    @Test
    void semLoginVolta401() throws Exception {
        mockMvc.perform(get("/api/students"))
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ apoio

    private UUID create(String name, String email, String cpf) throws Exception {
        String body = """
                { "name": "%s", "email": "%s", "cpf": "%s" }
                """.formatted(name, email, cpf);
        mockMvc.perform(post("/api/students").with(csrf()).cookie(adminCookie())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        return idOf(email);
    }

    private UUID idOf(String email) {
        // o JPA guarda os INSERTs na memória até precisar; flush() manda para o banco
        // antes de consultar por SQL puro
        entityManager.flush();
        return jdbc.queryForObject("""
                SELECT s.id FROM students s JOIN users u ON u.id = s.user_id WHERE u.email = ?
                """, UUID.class, email);
    }

    private void assign(UUID studentId, User instructor) {
        jdbc.update("UPDATE students SET instructor_id = ? WHERE id = ?", instructor.getId(), studentId);
    }

    private Cookie adminCookie() {
        User admin = User.invite("Admin", new Email("admin-logado@gymapp.com"), Role.ADMIN);
        return cookieOf(admin);
    }

    private Cookie cookieOf(User user) {
        return new Cookie("access_token", tokenService.createAccessToken(user));
    }
}
