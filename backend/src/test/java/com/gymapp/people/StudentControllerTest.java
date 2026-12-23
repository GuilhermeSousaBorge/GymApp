package com.gymapp.people;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.auth.Role;
import com.gymapp.auth.TokenService;
import com.gymapp.auth.User;
import com.gymapp.auth.UserRepository;
import com.gymapp.auth.UserStatus;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * B11 parte 1: ADMIN cadastra um aluno e consulta pelo id.
 *
 * POST /api/students   (só ADMIN)
 *   corpo: { name, email, cpf, birthDate?, phone?, healthNotes? }
 *   - cria um User com role STUDENT e status PENDING (sem senha: ela vem pelo convite no B12)
 *     chamando o UserService do módulo auth, NUNCA o UserRepository direto
 *   - cria o Student ligado a esse User (students.user_id)
 *   - 201 Created + header Location: /api/students/{id} + corpo StudentResponse
 *   - StudentResponse: { id, userId, name, email, cpf (formatado), birthDate, phone, healthNotes, instructorId }
 *
 * GET /api/students/{id}   (só ADMIN por enquanto; instrutor entra na parte 2)
 *   - 200 com StudentResponse, ou 404 STUDENT_NOT_FOUND
 *
 * Erros:
 *   400 VALIDATION_ERROR      name, email ou cpf em branco (Bean Validation, com "errors" por campo)
 *   400 INVALID_EMAIL         e-mail mal formado (vem do tipo Email do B3)
 *   400 INVALID_CPF           CPF inválido (vem do tipo Cpf do B3)
 *   409 EMAIL_ALREADY_IN_USE  já existe usuário com esse e-mail
 *   409 CPF_ALREADY_IN_USE    já existe aluno com esse CPF
 *   Em qualquer erro, NADA fica gravado (nem o User). Por isso o service confere
 *   e-mail e CPF repetidos ANTES de criar qualquer coisa, e tudo roda numa transação só.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class StudentControllerTest {

    private static final String VALID_BODY = """
            {
              "name": "  Maria Oliveira  ",
              "email": "Maria@GymApp.com",
              "cpf": "529.982.247-25",
              "birthDate": "1995-03-10",
              "phone": "11999998888",
              "healthNotes": "Asma leve"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    // ------------------------------------------------------------------ cadastrar

    @Test
    void adminCadastraAluno() throws Exception {
        mockMvc.perform(createAs(Role.ADMIN, VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/students/" + onlyStudent().getId())))
                .andExpect(jsonPath("$.id").value(onlyStudent().getId().toString()))
                .andExpect(jsonPath("$.name").value("Maria Oliveira"))
                .andExpect(jsonPath("$.email").value("maria@gymapp.com"))
                .andExpect(jsonPath("$.cpf").value("529.982.247-25"))
                .andExpect(jsonPath("$.birthDate").value("1995-03-10"))
                .andExpect(jsonPath("$.phone").value("11999998888"))
                .andExpect(jsonPath("$.healthNotes").value("Asma leve"))
                .andExpect(jsonPath("$.instructorId").doesNotExist());
    }

    @Test
    void cadastroCriaUsuarioStudentPendenteSemSenha() throws Exception {
        MvcResult result = mockMvc.perform(createAs(Role.ADMIN, VALID_BODY))
                .andExpect(status().isCreated())
                .andReturn();

        User user = userRepository.findByEmail(new Email("maria@gymapp.com")).orElseThrow();
        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
        assertThat(user.getStatus()).isEqualTo(UserStatus.PENDING);
        assertThat(user.getPasswordHash()).isNull();
        assertThat(onlyStudent().getUserId()).isEqualTo(user.getId());
        assertThat(result.getResponse().getContentAsString()).contains(user.getId().toString());
    }

    @Test
    void soNomeEmailECpfSaoObrigatorios() throws Exception {
        String minimal = """
                { "name": "João Lima", "email": "joao@gymapp.com", "cpf": "11144477735" }
                """;

        mockMvc.perform(createAs(Role.ADMIN, minimal))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cpf").value("111.444.777-35"))
                .andExpect(jsonPath("$.birthDate").doesNotExist())
                .andExpect(jsonPath("$.phone").doesNotExist())
                .andExpect(jsonPath("$.healthNotes").doesNotExist());
    }

    // ------------------------------------------------------------------ erros de dados

    @Test
    void camposObrigatoriosEmBrancoVoltam400ComErrosPorCampo() throws Exception {
        mockMvc.perform(createAs(Role.ADMIN, """
                        { "name": " ", "email": "", "cpf": null }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'email')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'cpf')]").exists());

        assertThat(studentRepository.count()).isZero();
    }

    @Test
    void cpfInvalidoVolta400() throws Exception {
        mockMvc.perform(createAs(Role.ADMIN, VALID_BODY.replace("529.982.247-25", "123.456.789-00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CPF"));

        assertThat(userRepository.findByEmail(new Email("maria@gymapp.com"))).isEmpty();
    }

    @Test
    void emailInvalidoVolta400() throws Exception {
        mockMvc.perform(createAs(Role.ADMIN, VALID_BODY.replace("Maria@GymApp.com", "isso-nao-e-email")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_EMAIL"));
    }

    @Test
    void emailJaUsadoVolta409ENaoCriaAluno() throws Exception {
        userRepository.save(User.invite("Outra Maria", new Email("maria@gymapp.com"), Role.INSTRUCTOR));

        mockMvc.perform(createAs(Role.ADMIN, VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_IN_USE"));

        assertThat(studentRepository.count()).isZero();
    }

    @Test
    void cpfJaUsadoVolta409ENaoDeixaUsuarioSobrando() throws Exception {
        mockMvc.perform(createAs(Role.ADMIN, VALID_BODY)).andExpect(status().isCreated());
        String sameCpf = VALID_BODY.replace("Maria@GymApp.com", "outra@gymapp.com");

        mockMvc.perform(createAs(Role.ADMIN, sameCpf))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CPF_ALREADY_IN_USE"));

        // o User do segundo cadastro não pode ter ficado gravado sem aluno
        assertThat(userRepository.findByEmail(new Email("outra@gymapp.com"))).isEmpty();
        assertThat(studentRepository.count()).isEqualTo(1);
    }

    // ------------------------------------------------------------------ quem pode cadastrar

    @Test
    void semLoginVolta401() throws Exception {
        mockMvc.perform(post("/api/students").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void instrutorNaoCadastra() throws Exception {
        mockMvc.perform(createAs(Role.INSTRUCTOR, VALID_BODY))
                .andExpect(status().isForbidden());
        assertThat(studentRepository.count()).isZero();
    }

    @Test
    void alunoNaoCadastra() throws Exception {
        mockMvc.perform(createAs(Role.STUDENT, VALID_BODY))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ consultar

    @Test
    void adminConsultaAlunoPeloId() throws Exception {
        mockMvc.perform(createAs(Role.ADMIN, VALID_BODY)).andExpect(status().isCreated());
        Student student = onlyStudent();

        mockMvc.perform(get("/api/students/{id}", student.getId()).cookie(accessCookie(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(student.getId().toString()))
                .andExpect(jsonPath("$.userId").value(student.getUserId().toString()))
                .andExpect(jsonPath("$.name").value("Maria Oliveira"))
                .andExpect(jsonPath("$.email").value("maria@gymapp.com"))
                .andExpect(jsonPath("$.cpf").value("529.982.247-25"));
    }

    @Test
    void alunoInexistenteVolta404() throws Exception {
        mockMvc.perform(get("/api/students/{id}", "00000000-0000-0000-0000-000000000000")
                        .cookie(accessCookie(Role.ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
    }

    @Test
    void alunoNaoConsultaOutroAluno() throws Exception {
        mockMvc.perform(createAs(Role.ADMIN, VALID_BODY)).andExpect(status().isCreated());

        mockMvc.perform(get("/api/students/{id}", onlyStudent().getId()).cookie(accessCookie(Role.STUDENT)))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ apoio

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder createAs(Role role, String body) {
        return post("/api/students").with(csrf())
                .cookie(accessCookie(role))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private Cookie accessCookie(Role role) {
        // não precisa estar no banco: o token só carrega id e papel
        User user = User.invite("Logado", new Email("logado-" + role.name().toLowerCase() + "@gymapp.com"), role);
        return new Cookie("access_token", tokenService.createAccessToken(user));
    }

    private Student onlyStudent() {
        assertThat(studentRepository.count()).isEqualTo(1);
        return studentRepository.findAll().getFirst();
    }
}
