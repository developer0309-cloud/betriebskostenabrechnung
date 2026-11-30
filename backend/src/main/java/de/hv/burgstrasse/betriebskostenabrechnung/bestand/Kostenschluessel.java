package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

/**
 * Bekannte Kostenschlüssel laut Domänenmodell. Schlüsselwert und Beschreibung sind fest.
 */
public enum Kostenschluessel {
    WOHNFLAECHE("Wohnfläche", "Umlage nach Wohnfläche in Quadratmeter"),
    DIREKT("direkt", "Direkte Kostenzuordnung"),
    RWM("RWM", "Anzahl Rauchwarnmelder");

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
}
