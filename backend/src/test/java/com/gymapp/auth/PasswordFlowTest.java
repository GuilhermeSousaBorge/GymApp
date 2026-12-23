package com.gymapp.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymapp.TestcontainersConfiguration;
import com.gymapp.shared.domain.Email;
import com.gymapp.shared.mail.EmailMessage;
import com.gymapp.shared.mail.RecordingEmailSender;

import jakarta.servlet.http.Cookie;

import java.time.ZonedDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * B12: definir senha (convite) e "esqueci a senha".
 *
 * POST /api/auth/password/set     { token, password } → 204
 *      token inexistente, usado ou vencido → 400 INVALID_PASSWORD_TOKEN
 *      senha com menos de 8 caracteres → 400 VALIDATION_ERROR
 *      efeitos: usuário ACTIVE com a senha nova, token usado, refresh tokens do usuário revogados
 * POST /api/auth/password/forgot  { email } → SEMPRE 202 (não revela se o e-mail existe)
 *      se o usuário existe e não está INACTIVE: gera token RESET e manda o link
 *
 * Todo convite (UserService.invite) gera um token INVITE e manda o link.
 * O link é {app.frontend.url}/definir-senha?token={token cru}.
 * Gerar um token novo invalida os pendentes do mesmo usuário.
 * O e-mail só sai DEPOIS do commit (@TransactionalEventListener AFTER_COMMIT).
 *
 * ATENÇÃO: esta classe NÃO é @Transactional, de propósito. Com rollback no fim
 * de cada teste, o commit nunca acontece e nenhum e-mail sairia.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, PasswordFlowTest.FakeMail.class})
@ActiveProfiles("test")
class PasswordFlowTest {

    private static final Pattern TOKEN_IN_LINK =
            Pattern.compile("http://localhost:3000/definir-senha\\?token=([A-Za-z0-9_-]+)");

    @TestConfiguration(proxyBeanMethods = false)
    static class FakeMail {
        @Bean
        @Primary
        RecordingEmailSender recordingEmailSender() {
            return new RecordingEmailSender();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RecordingEmailSender mail;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private PasswordTokenRepository passwordTokenRepository;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    @AfterEach
    void clean() {
        passwordTokenRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
        mail.clear();
    }

    // ------------------------------------------------------------------ convite

    @Test
    void conviteMandaEmailComLinkParaDefinirSenha() {
        userService.invite("Carlos Instrutor", new Email("carlos@gymapp.com"), Role.INSTRUCTOR);

        assertThat(mail.sent()).hasSize(1);
        EmailMessage message = mail.sent().getFirst();
        assertThat(message.to()).isEqualTo(new Email("carlos@gymapp.com"));
        assertThat(message.subject()).isNotBlank();
        assertThat(message.body()).containsPattern(TOKEN_IN_LINK);

        User carlos = userRepository.findByEmail(new Email("carlos@gymapp.com")).orElseThrow();
        assertThat(passwordTokenRepository.findAll())
                .singleElement()
                .satisfies(token -> {
                    assertThat(token.getUserId()).isEqualTo(carlos.getId());
                    assertThat(token.getPurpose()).isEqualTo(PasswordTokenPurpose.INVITE);
                    // o banco guarda só o hash, nunca o token que foi no e-mail
                    assertThat(token.getTokenHash()).isEqualTo(tokenService.sha256(tokenFrom(message)));
                });
    }

    @Test
    void emailSoSaiDepoisDoCommit() {
        transactionTemplate.executeWithoutResult(status -> {
            userService.invite("Carlos Instrutor", new Email("carlos@gymapp.com"), Role.INSTRUCTOR);
            status.setRollbackOnly(); // algo deu errado depois do convite: tudo é desfeito
        });

        assertThat(mail.sent()).isEmpty();
        assertThat(userRepository.findByEmail(new Email("carlos@gymapp.com"))).isEmpty();
    }

    // ------------------------------------------------------------------ definir senha

    @Test
    void definirSenhaPeloConviteAtivaOUsuarioEPermiteLogin() throws Exception {
        String token = inviteAndGetToken("carlos@gymapp.com");

        mockMvc.perform(setPassword(token, "senha-nova-123"))
                .andExpect(status().isNoContent());

        User carlos = userRepository.findByEmail(new Email("carlos@gymapp.com")).orElseThrow();
        assertThat(carlos.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(passwordEncoder.matches("senha-nova-123", carlos.getPasswordHash())).isTrue();

        mockMvc.perform(login("carlos@gymapp.com", "senha-nova-123"))
                .andExpect(status().isOk());
    }

    @Test
    void tokenSoServeUmaVez() throws Exception {
        String token = inviteAndGetToken("carlos@gymapp.com");
        mockMvc.perform(setPassword(token, "senha-nova-123")).andExpect(status().isNoContent());

        mockMvc.perform(setPassword(token, "outra-senha-456"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSWORD_TOKEN"));
    }

    @Test
    void tokenInventadoVolta400() throws Exception {
        mockMvc.perform(setPassword("token-que-nunca-existiu", "senha-nova-123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSWORD_TOKEN"));
    }

    @Test
    void tokenVencidoVolta400() throws Exception {
        User ana = userRepository.save(User.invite("Ana Aluna", new Email("ana@gymapp.com"), Role.STUDENT));
        passwordTokenRepository.save(PasswordToken.issue(ana.getId(), tokenService.sha256("token-vencido"),
                PasswordTokenPurpose.INVITE, ZonedDateTime.now().minusMinutes(1)));

        mockMvc.perform(setPassword("token-vencido", "senha-nova-123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSWORD_TOKEN"));
    }

    @Test
    void senhaCurtaVolta400ApontandoOCampo() throws Exception {
        String token = inviteAndGetToken("carlos@gymapp.com");

        mockMvc.perform(setPassword(token, "1234567"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[?(@.field == 'password')]").exists());
    }

    @Test
    void definirSenhaSemCsrfVolta403() throws Exception {
        mockMvc.perform(post("/api/auth/password/set")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"token\": \"qualquer\", \"password\": \"senha-nova-123\" }"))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ esqueci a senha

    @Test
    void esqueciASenhaDeEmailCadastradoMandaLink() throws Exception {
        activeUser("ana@gymapp.com", "senha-antiga-123");

        mockMvc.perform(forgot("ANA@gymapp.com"))
                .andExpect(status().isAccepted());

        assertThat(mail.sent()).singleElement()
                .satisfies(message -> {
                    assertThat(message.to()).isEqualTo(new Email("ana@gymapp.com"));
                    assertThat(message.body()).containsPattern(TOKEN_IN_LINK);
                });
        assertThat(passwordTokenRepository.findAll()).singleElement()
                .extracting(PasswordToken::getPurpose).isEqualTo(PasswordTokenPurpose.RESET);
    }

    @Test
    void esqueciASenhaDeEmailDesconhecidoTambemVolta202MasNaoMandaNada() throws Exception {
        mockMvc.perform(forgot("ninguem@gymapp.com"))
                .andExpect(status().isAccepted());

        assertThat(mail.sent()).isEmpty();
    }

    @Test
    void usuarioInativoNaoRecebeLink() throws Exception {
        User ana = activeUser("ana@gymapp.com", "senha-antiga-123");
        userService.deactivate(ana.getId());

        mockMvc.perform(forgot("ana@gymapp.com"))
                .andExpect(status().isAccepted());

        assertThat(mail.sent()).isEmpty();
    }

    @Test
    void linkNovoInvalidaOAnterior() throws Exception {
        activeUser("ana@gymapp.com", "senha-antiga-123");
        mockMvc.perform(forgot("ana@gymapp.com"));
        mockMvc.perform(forgot("ana@gymapp.com"));
        String first = tokenFrom(mail.sent().get(0));
        String second = tokenFrom(mail.sent().get(1));

        mockMvc.perform(setPassword(first, "senha-nova-123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSWORD_TOKEN"));
        mockMvc.perform(setPassword(second, "senha-nova-123"))
                .andExpect(status().isNoContent());
    }

    @Test
    void trocarASenhaDerrubaAsSessoesAbertas() throws Exception {
        activeUser("ana@gymapp.com", "senha-antiga-123");
        Cookie oldSession = mockMvc.perform(login("ana@gymapp.com", "senha-antiga-123"))
                .andReturn().getResponse().getCookie("refresh_token");

        mockMvc.perform(forgot("ana@gymapp.com"));
        mockMvc.perform(setPassword(tokenFrom(mail.sent().getFirst()), "senha-nova-123"))
                .andExpect(status().isNoContent());

        // a sessão de antes da troca (talvez de quem roubou a senha) não renova mais
        mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(oldSession))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(login("ana@gymapp.com", "senha-antiga-123"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(login("ana@gymapp.com", "senha-nova-123"))
                .andExpect(status().isOk());
    }

    // ------------------------------------------------------------------ apoio

    private String inviteAndGetToken(String email) {
        userService.invite("Convidado", new Email(email), Role.INSTRUCTOR);
        return tokenFrom(mail.sent().getLast());
    }

    private User activeUser(String email, String password) {
        User user = User.invite("Ana Aluna", new Email(email), Role.STUDENT);
        user.definePassword(passwordEncoder.encode(password));
        return userRepository.save(user);
    }

    private static String tokenFrom(EmailMessage message) {
        Matcher matcher = TOKEN_IN_LINK.matcher(message.body());
        assertThat(matcher.find()).as("link com token no corpo do e-mail").isTrue();
        return matcher.group(1);
    }

    private MockHttpServletRequestBuilder setPassword(String token, String password) {
        return post("/api/auth/password/set").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ \"token\": \"%s\", \"password\": \"%s\" }".formatted(token, password));
    }

    private MockHttpServletRequestBuilder forgot(String email) {
        return post("/api/auth/password/forgot").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ \"email\": \"%s\" }".formatted(email));
    }

    private MockHttpServletRequestBuilder login(String email, String password) {
        return post("/api/auth/login").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ \"email\": \"%s\", \"password\": \"%s\" }".formatted(email, password));
    }
}
