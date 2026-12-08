package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.util.Arrays;
import java.util.Optional;

/**
 * Bekannte Kostenschlüssel laut Domänenmodell. Schlüsselwert und Beschreibung sind fest.
 */
public enum Kostenschluessel {
    WOHNFLAECHE("Wohnfläche", "Umlage nach Wohnfläche in Quadratmeter"),
    MIETFLAECHE("Mietfläche", "Umlage nach vermieteter Fläche in Quadratmeter"),
    WOHNEINHEIT("Wohneinheit", "Umlage nach Anzahl Wohneinheiten"),
    ANZAHL_RAUCHWARNMELDER(
            "Anzahl Rauchwarnmelder", "Umlage nach Anzahl der installierten Rauchwarnmelder"),
    DIREKT("direkt", "Direkte Kostenzuordnung"),
    PERSONEN("Personen", "Anzahl Personen");

    private final String schluesselwert;
    private final String beschreibung;

    Kostenschluessel(String schluesselwert, String beschreibung) {
        this.schluesselwert = schluesselwert;
        this.beschreibung = beschreibung;
    }

    public String schluesselwert() {
        return schluesselwert;
    }

    public String beschreibung() {
        return beschreibung;
    }

    public static Optional<Kostenschluessel> von(String schluesselwert) {
        if (schluesselwert == null) {
            return Optional.empty();
        }
        String gesucht = schluesselwert.trim();
        return Arrays.stream(values()).filter(wert -> wert.schluesselwert.equals(gesucht)).findFirst();
    }
}
