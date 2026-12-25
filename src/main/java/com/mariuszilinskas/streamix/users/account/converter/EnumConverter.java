package com.mariuszilinskas.streamix.users.account.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Persists a set of enum values as a comma-separated string in the database.
 *
 * @param <E> the enum type this converter handles
 */
@Converter
public abstract class EnumConverter<E extends Enum<E>> implements AttributeConverter<Set<E>, String> {

    private final Class<E> enumType;

    protected EnumConverter(Class<E> enumType) {
        this.enumType = enumType;
    }

    @Override
    public String convertToDatabaseColumn(Set<E> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "";
        }

        return attribute.stream()
                .map(Enum::name)
                .sorted()
                .collect(Collectors.joining(","));
    }

    @Override
    public Set<E> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return Set.of();
        }

        return Arrays.stream(dbData.split(","))
                .map(String::trim)
                .map(name -> Enum.valueOf(enumType, name))
                .collect(Collectors.toUnmodifiableSet());
    }

}
