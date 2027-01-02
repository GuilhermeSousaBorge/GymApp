package com.gymapp.training;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * A ficha inteira, numa requisição só. A ordem das listas é a ordem dos treinos e dos exercícios.
 * O @Valid dentro do List faz a validação entrar em cada item; sem ele, só a lista seria conferida.
 */
public record ProgramRequest(
        @NotBlank
        @Size(max = 100)
        String name,
        @Size(max = 200)
        String goal,
        @NotNull
        List<@NotNull @Valid WorkoutRequest> workouts
) {
}
