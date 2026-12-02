package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.Year;
import org.junit.jupiter.api.Test;

class AbrechnungsjahrzeitraumTest {
    @Test
    void gehtVomErstenJanuarBisEinunddreissigstenDezember() {
        Abrechnungsjahrzeitraum zeitraum = Abrechnungsjahrzeitraum.aus(2025);
        assertEquals(LocalDate.of(2025, 1, 1), zeitraum.von());
        assertEquals(LocalDate.of(2025, 12, 31), zeitraum.bis());
        assertEquals(2025, zeitraum.jahr());
    }

    @Test
    void ausYearUndAbrechnungsjahr() {
        assertEquals(LocalDate.of(2024, 1, 1), Abrechnungsjahrzeitraum.aus(Year.of(2024)).von());
        Abrechnungsjahr jahr = new Abrechnungsjahr();
        jahr.jahr = 2026;
        Abrechnungsjahrzeitraum zeitraum = Abrechnungsjahrzeitraum.aus(jahr);
        assertEquals(LocalDate.of(2026, 12, 31), zeitraum.bis());
    }

    @Test
    void dauerEntsprichtSchaltjahrUndNormaljahr() {
        assertEquals(365, Abrechnungsjahrzeitraum.aus(2025).dauer().tage());
        assertEquals(366, Abrechnungsjahrzeitraum.aus(2024).dauer().tage());
    }

    @Test
    void abrechnungsjahrDelegiertAnZeitraum() {
        Abrechnungsjahr jahr = new Abrechnungsjahr();
        jahr.jahr = 2025;
        assertEquals(LocalDate.of(2025, 1, 1), jahr.von());
        assertEquals(LocalDate.of(2025, 12, 31), jahr.bis());
        assertEquals(jahr.von(), jahr.zeitraum().von());
        assertEquals(jahr.bis(), jahr.zeitraum().bis());
    }

    @Test
    void ungueltigerZeitraumWirdAbgelehnt() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Abrechnungsjahrzeitraum(LocalDate.of(2025, 1, 2), LocalDate.of(2025, 12, 31)));
        assertThrows(
                IllegalArgumentException.class,
                () -> new Abrechnungsjahrzeitraum(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31)));
    }
}
