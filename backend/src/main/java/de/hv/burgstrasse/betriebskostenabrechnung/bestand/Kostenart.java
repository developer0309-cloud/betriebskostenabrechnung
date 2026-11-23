package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.util.Arrays;
import java.util.Optional;

public enum Kostenart {
    ABWASSERKOSTEN_HH("Abwasserkosten HH"),
    ABWASSERKOSTEN_VH("Abwasserkosten VH"),
    ALLGEMEINSTROM("Allgemeinstrom"),
    DIREKTE_KOSTEN("Direkte Kosten"),
    GEBAEUDEREINIGUNG("Gebäudereinigung"),
    GRUNDSTEUER("Grundsteuer"),
    HEIZUNG_GRUNDKOSTEN("Heizung Grundkosten"),
    HEIZUNG_VERBRAUCHSKOSTEN("Heizung Verbrauchskosten"),
    MIETE_KALTWASSERZAEHLER("Miete Kaltwasserzähler"),
    MUELLABFUHR("Müllabfuhr"),
    NIEDERSCHLAGSWASSER("Niederschlagswasser"),
    RAUCHWARNMELDER_WARTUNG("Rauchwarnmelder Wartung"),
    STRASSENREINIGUNG("Straßenreinigung"),
    THURA_KALTWASSERABRECHNUNG("Thura Kaltwasserabrechnung"),
    VERSICHERUNGEN("Versicherungen"),
    WARMWASSER_GRUNDKOSTEN("Warmwasser Grundkosten"),
    WARMWASSER_VERBRAUCHSKOSTEN("Warmwasser Verbrauchskosten"),
    WASSERKOSTEN_HH("Wasserkosten HH"),
    WASSERKOSTEN_VH("Wasserkosten VH");

    private final String bezeichnung;

    Kostenart(String bezeichnung) {
        this.bezeichnung = bezeichnung;
    }

    public String bezeichnung() {
        return bezeichnung;
    }

    public static Optional<Kostenart> von(String bezeichnung) {
        if (bezeichnung == null) {
            return Optional.empty();
        }
        return Arrays.stream(values()).filter(art -> art.bezeichnung.equals(bezeichnung.trim())).findFirst();
    }
}
