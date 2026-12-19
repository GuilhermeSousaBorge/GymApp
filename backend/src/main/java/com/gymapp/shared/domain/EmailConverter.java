package com.gymapp.shared.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;


@Converter(autoApply = true)
public class EmailConverter implements AttributeConverter<Email, String> {
    @Override
    public String convertToDatabaseColumn(Email attribute) {
        if(attribute == null) return null;
        return attribute.value();
    }

    @Override
    public Email convertToEntityAttribute(String dbData) {
        if(dbData == null) return null;
        return new Email(dbData);
    }
}
