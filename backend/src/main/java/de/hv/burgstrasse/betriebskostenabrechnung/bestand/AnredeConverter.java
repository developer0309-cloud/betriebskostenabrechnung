package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class AnredeConverter implements AttributeConverter<Anrede, String> {
    @Override
    public String convertToDatabaseColumn(Anrede anrede) {
        return anrede == null ? null : anrede.bezeichnung();
    }

    @Override
    public Anrede convertToEntityAttribute(String bezeichnung) {
        return Anrede.von(bezeichnung).orElse(null);
    }
}
