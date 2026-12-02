package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.time.Year;
import java.util.Objects;

/**
 * Anzahl der Tage im Abrechnungsjahr (Kalenderjahr): 365 bzw. 366 im Schaltjahr.
 */
public record Abrechnungsjahrdauer(int tage) {
    public Abrechnungsjahrdauer {
        if (tage != 365 && tage != 366) {
            throw new IllegalArgumentException(
                    "Abrechnungsjahrdauer muss 365 oder 366 Tage sein, war: " + tage);
        }
    }

    public static Abrechnungsjahrdauer aus(Abrechnungsjahr abrechnungsjahr) {
        Objects.requireNonNull(abrechnungsjahr, "abrechnungsjahr");
        return aus(abrechnungsjahr.jahr);
    }

    public static Abrechnungsjahrdauer aus(Year jahr) {
        Objects.requireNonNull(jahr, "jahr");
        return new Abrechnungsjahrdauer(jahr.length());
    }

    public static Abrechnungsjahrdauer aus(int jahr) {
        return aus(Year.of(jahr));
    }
}
