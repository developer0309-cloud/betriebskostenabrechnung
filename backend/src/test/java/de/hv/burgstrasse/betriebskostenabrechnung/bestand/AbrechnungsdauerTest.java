package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class AbrechnungsdauerTest {
    private static final Abrechnungsjahrzeitraum JAHR_2025 = Abrechnungsjahrzeitraum.aus(2025);
    private static final Abrechnungsjahrzeitraum JAHR_2024 = Abrechnungsjahrzeitraum.aus(2024);

    @Test
    void teilueberlappungZaehltSchnittTage() {
        Mietvertrag vertrag = vertrag(LocalDate.of(2025, 6, 1), LocalDate.of(2025, 6, 30));
        assertEquals(30, Abrechnungsdauer.aus(vertrag, JAHR_2025).tage());
    }

    @Test
    void vollesJahrEntsprichtAbrechnungsjahrdauer() {
        Mietvertrag vertrag = vertrag(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31));
        assertEquals(366, Abrechnungsdauer.aus(vertrag, JAHR_2024).tage());
        assertEquals(JAHR_2024.dauer().tage(), Abrechnungsdauer.aus(vertrag, JAHR_2024).tage());

        Mietvertrag uebergreifend = vertrag(LocalDate.of(2023, 1, 1), LocalDate.of(2026, 12, 31));
        assertEquals(365, Abrechnungsdauer.aus(uebergreifend, JAHR_2025).tage());
    }

    @Test
    void keinSchnittErgibtNull() {
        Mietvertrag vorher = vertrag(LocalDate.of(2023, 1, 1), LocalDate.of(2023, 12, 31));
        Mietvertrag nachher = vertrag(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        assertEquals(0, Abrechnungsdauer.aus(vorher, JAHR_2025).tage());
        assertEquals(0, Abrechnungsdauer.aus(nachher, JAHR_2025).tage());
    }

    @Test
    void randtageAmJahreswechselSindInklusiv() {
        Mietvertrag ende = vertrag(LocalDate.of(2024, 12, 31), LocalDate.of(2025, 1, 1));
        assertEquals(1, Abrechnungsdauer.aus(ende, JAHR_2024).tage());
        assertEquals(1, Abrechnungsdauer.aus(ende, JAHR_2025).tage());
    }

    @Test
    void negativeTageWerdenAbgelehnt() {
        assertThrows(IllegalArgumentException.class, () -> new Abrechnungsdauer(-1));
    }

    private static Mietvertrag vertrag(LocalDate beginn, LocalDate ende) {
        Mietvertrag vertrag = new Mietvertrag();
        vertrag.vertragsbeginn = beginn;
        vertrag.vertragsende = ende;
        return vertrag;
    }
}
