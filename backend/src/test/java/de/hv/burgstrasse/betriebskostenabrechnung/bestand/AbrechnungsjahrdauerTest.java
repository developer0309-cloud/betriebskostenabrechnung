package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Year;
import org.junit.jupiter.api.Test;

class AbrechnungsjahrdauerTest {
    @Test
    void nichtSchaltjahrHat365Tage() {
        assertEquals(365, Abrechnungsjahrdauer.aus(2025).tage());
        assertEquals(365, Abrechnungsjahrdauer.aus(Year.of(2025)).tage());
    }

    @Test
    void schaltjahrHat366Tage() {
        assertEquals(366, Abrechnungsjahrdauer.aus(2024).tage());
        assertEquals(366, Abrechnungsjahrdauer.aus(Year.of(2024)).tage());
    }

    @Test
    void ausAbrechnungsjahrUebernimmtJahr() {
        Abrechnungsjahr jahr = new Abrechnungsjahr();
        jahr.jahr = 2024;
        assertEquals(366, Abrechnungsjahrdauer.aus(jahr).tage());
    }

    @Test
    void dauerAusZeitraumStimmtUeberein() {
        assertEquals(
                Abrechnungsjahrdauer.aus(2024),
                Abrechnungsjahrzeitraum.aus(2024).dauer());
        assertEquals(
                Abrechnungsjahrdauer.aus(2025),
                Abrechnungsjahrzeitraum.aus(2025).dauer());
    }

    @Test
    void ungueltigeTageWerdenAbgelehnt() {
        assertThrows(IllegalArgumentException.class, () -> new Abrechnungsjahrdauer(364));
        assertThrows(IllegalArgumentException.class, () -> new Abrechnungsjahrdauer(367));
    }
}
