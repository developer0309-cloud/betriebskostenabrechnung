package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.time.LocalDate;
import java.time.Year;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Zeitraum des Abrechnungsjahres vom 1. Januar bis zum 31. Dezember, jeweils einschließlich.
 */
public record Abrechnungsjahrzeitraum(LocalDate von, LocalDate bis) {
    public Abrechnungsjahrzeitraum {
        Objects.requireNonNull(von, "von");
        Objects.requireNonNull(bis, "bis");
        if (von.getMonthValue() != 1
                || von.getDayOfMonth() != 1
                || bis.getMonthValue() != 12
                || bis.getDayOfMonth() != 31
                || von.getYear() != bis.getYear()) {
            throw new IllegalArgumentException(
                    "Abrechnungsjahrzeitraum muss 1. Januar bis 31. Dezember desselben Jahres sein, war: "
                            + von
                            + " bis "
                            + bis);
        }
    }

    public static Abrechnungsjahrzeitraum aus(Abrechnungsjahr abrechnungsjahr) {
        Objects.requireNonNull(abrechnungsjahr, "abrechnungsjahr");
        return aus(abrechnungsjahr.jahr);
    }

    public static Abrechnungsjahrzeitraum aus(Year jahr) {
        Objects.requireNonNull(jahr, "jahr");
        int wert = jahr.getValue();
        return new Abrechnungsjahrzeitraum(LocalDate.of(wert, 1, 1), LocalDate.of(wert, 12, 31));
    }

    public static Abrechnungsjahrzeitraum aus(int jahr) {
        return aus(Year.of(jahr));
    }

    public int jahr() {
        return von.getYear();
    }

    /** Anzahl der Tage dieses Zeitraums (inklusive beider Enden). */
    public Abrechnungsjahrdauer dauer() {
        return new Abrechnungsjahrdauer((int) ChronoUnit.DAYS.between(von, bis) + 1);
    }
}
