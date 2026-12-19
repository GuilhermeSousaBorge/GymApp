package com.gymapp.shared.domain;

import com.gymapp.shared.error.InvalidDataException;

import java.util.regex.Pattern;

public record Cpf(String value) {

    private static final Pattern CPF_PATTERN = Pattern.compile("\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}|(\\d{11})");

    public Cpf {
        if(value == null || !CPF_PATTERN.matcher(value).matches()) throw new InvalidDataException("CPF invalido", "INVALID_CPF");
        value = value.replaceAll("\\D", "");

        if(!isValidCpf(value)) throw new InvalidDataException("CPF invalido", "INVALID_CPF");
    }

    public String formatted(){
        return value.substring(0,3) + '.' + value.substring(3,6) + '.' + value.substring(6,9) + '-' + value.substring(9,11);
    }

    private static boolean isValidCpf(String cpf) {
        if (cpf.length() != 11 || cpf.matches("(\\d)\\1{10}")) return false;
        for (int i = 9; i < 11; i++) {
            int soma = 0;
            for (int j = 0; j < i; j++) {
                soma += (cpf.charAt(j) - '0') * ((i + 1) - j);
            }
            int dv = (soma * 10 % 11) % 10;
            if (dv != cpf.charAt(i) - '0') return false;
        }
        return true;
    }
}
