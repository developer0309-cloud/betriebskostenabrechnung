package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.math.BigDecimal;

/**
 * Gesamtbezugsgröße für flächenbezogene Umlagen: {@link Kostenschluessel#WOHNFLAECHE} → Konstante
 * WFl, {@link Kostenschluessel#MIETFLAECHE} → Konstante MFl.
 */
final class FlaechenGesamtbezugsgröße {
    static final String KONSTANTE_WOHNFLAECHE = "WFl";
    static final String KONSTANTE_MIETFLAECHE = "MFl";

    private FlaechenGesamtbezugsgröße() {}

    static boolean istFlaechenSchluessel(Kostenschluessel schluessel) {
        return schluessel == Kostenschluessel.WOHNFLAECHE
                || schluessel == Kostenschluessel.MIETFLAECHE;
    }

    static BigDecimal fuer(Kostenschluessel schluessel) {
        if (schluessel == Kostenschluessel.WOHNFLAECHE) {
            return laden(KONSTANTE_WOHNFLAECHE, "Wohnfläche");
        }
        if (schluessel == Kostenschluessel.MIETFLAECHE) {
            return laden(KONSTANTE_MIETFLAECHE, "Mietfläche");
        }
        throw new IllegalArgumentException(
                "Kein Flächen-Kostenschlüssel: "
                        + (schluessel == null ? "null" : schluessel.schluesselwert()));
    }

    private static BigDecimal laden(String kuerzel, String name) {
        Konstante konstante = Konstante.findById(kuerzel);
        if (konstante == null || konstante.wert == null) {
            throw new IllegalStateException("Konstante " + kuerzel + " (" + name + ") fehlt");
        }
        return konstante.wert;
    }
}
