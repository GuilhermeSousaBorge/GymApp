package com.gymapp.shared.domain;

import com.gymapp.shared.error.InvalidDataException;

public record Money(long cents) {

    public Money {
        if(cents < 0) throw new InvalidDataException("O valor não pode ser negativo", "INVALID_MONEY");
    }
}
