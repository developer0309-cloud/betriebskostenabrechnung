package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Arrays;
import java.util.Optional;

/** Optionale Anrede einer natürlichen Person: Herr oder Frau. */
public enum Anrede {
    HERR("Herr"),
    FRAU("Frau");

    private final String bezeichnung;

    Anrede(String bezeichnung) {
        this.bezeichnung = bezeichnung;
    }

    @JsonValue
    public String bezeichnung() {
        return bezeichnung;
    }

    public static Optional<Anrede> von(String bezeichnung) {
        if (bezeichnung == null || bezeichnung.isBlank()) {
            return Optional.empty();
        }
        String normalisiert = bezeichnung.trim();
        return Arrays.stream(values())
                .filter(wert -> wert.bezeichnung.equals(normalisiert))
                .findFirst();
    }

    @JsonCreator
    public static Anrede vonJson(String bezeichnung) {
        if (bezeichnung == null || bezeichnung.isBlank()) {
            return null;
        }
        return von(bezeichnung)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Anrede muss Herr oder Frau sein."));
    }
}
