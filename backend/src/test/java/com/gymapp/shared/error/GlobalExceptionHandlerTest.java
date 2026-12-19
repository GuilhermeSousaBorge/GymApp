package com.gymapp.shared.error;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Testa o formato dos erros (ADR 005) sem subir a aplicação inteira:
 * um controller falso, criado só para o teste, dispara cada tipo de erro.
 */
class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new FakeController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void businessExceptionViraProblemDetailComStatusECode() throws Exception {
        mockMvc.perform(get("/fake/conflict"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("FAKE_CONFLICT"))
                .andExpect(jsonPath("$.detail").value("Já existe um registro igual"))
                .andExpect(jsonPath("$.instance").value("/fake/conflict"));
    }

    @Test
    void erroDeValidacaoVolta400ComErrosPorCampo() throws Exception {
        String body = """
                { "name": "", "email": "nao-e-email" }
                """;

        mockMvc.perform(post("/fake/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("name", "email")))
                .andExpect(jsonPath("$.errors[0].message").isNotEmpty());
    }

    @Test
    void jsonMalformadoVolta400EmProblemDetail() throws Exception {
        mockMvc.perform(post("/fake/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ isso não é json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    // ---- apoio do teste: não existe no código de produção ----

    static class FakeConflictException extends BusinessException {
        FakeConflictException() {
            super("Já existe um registro igual", HttpStatus.CONFLICT, "FAKE_CONFLICT");
        }
    }

    record FakeRequest(@NotBlank String name, @NotBlank @Email String email) {
    }

    @RestController
    static class FakeController {

        @GetMapping("/fake/conflict")
        void conflict() {
            throw new FakeConflictException();
        }

        @PostMapping("/fake/validate")
        void validate(@Valid @RequestBody FakeRequest request) {
        }
    }
}
