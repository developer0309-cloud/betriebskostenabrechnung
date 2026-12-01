package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class KostenschluesselConverter implements AttributeConverter<Kostenschluessel, String> {
    @Override
    public String convertToDatabaseColumn(Kostenschluessel schluessel) {
        return schluessel == null ? null : schluessel.schluesselwert();
    }

    @Override
    public Kostenschluessel convertToEntityAttribute(String schluesselwert) {
        return Kostenschluessel.von(schluesselwert).orElse(null);
    }
}
