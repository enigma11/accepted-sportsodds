package com.accepted.sportsoddsapi.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.stream.Stream;

@Converter(autoApply = true)
public class SportConverter implements AttributeConverter<Sport, Integer> {

    @Override
    public Integer convertToDatabaseColumn(Sport sport) {
        if (sport == null) {
            return null;
        }
        return sport.getId();
    }

    @Override
    public Sport convertToEntityAttribute(Integer id) {
        if (id == null) {
            return null;
        }
        return Stream.of(Sport.values())
                .filter(s -> s.getId() == id)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown sport id: " + id));
    }
}