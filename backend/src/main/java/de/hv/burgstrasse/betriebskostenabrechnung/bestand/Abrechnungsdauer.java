package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Anzahl der Tage, in denen ein Mietvertrag im Abrechnungsjahrzeitraum gültig ist
 * (Schnitt Vertragszeit ∩ Abrechnungsjahrzeitraum, inklusive). Ohne Schnitt: 0.
 */
public record Abrechnungsdauer(int tage) {
    public Abrechnungsdauer {
        if (tage < 0) {
            throw new IllegalArgumentException("Abrechnungsdauer darf nicht negativ sein, war: " + tage);
        }
    }

    public static Abrechnungsdauer aus(Mietvertrag vertrag, Abrechnungsjahrzeitraum jahrzeitraum) {
        Objects.requireNonNull(vertrag, "vertrag");
        Objects.requireNonNull(jahrzeitraum, "jahrzeitraum");
        Objects.requireNonNull(vertrag.vertragsbeginn, "vertragsbeginn");
        Objects.requireNonNull(vertrag.vertragsende, "vertragsende");

        LocalDate von = vertrag.vertragsbeginn.isAfter(jahrzeitraum.von())
                ? vertrag.vertragsbeginn
                : jahrzeitraum.von();
        LocalDate bis = vertrag.vertragsende.isBefore(jahrzeitraum.bis())
                ? vertrag.vertragsende
                : jahrzeitraum.bis();
        if (von.isAfter(bis)) {
            return new Abrechnungsdauer(0);
        }
        return new Abrechnungsdauer((int) ChronoUnit.DAYS.between(von, bis) + 1);
    }
}
