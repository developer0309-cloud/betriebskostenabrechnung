package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class VertragsregelnTest {
    @Test
    void identifikationEnthaeltKuerzelEinheitUndNummer() {
        assertEquals("VH-EG-1", Vertragsregeln.identifikation("VH", "EG", 1));
        assertEquals("HH-1. OG-12", Vertragsregeln.identifikation("HH", "1. OG", 12));
    }

    @Test
    void nummerWirdAusIdentifikationGelesen() {
        assertEquals(Optional.of(1L), Vertragsregeln.nummerAus("VH-EG-1"));
        assertEquals(Optional.of(12L), Vertragsregeln.nummerAus("HH-1. OG-12"));
        assertEquals(Optional.empty(), Vertragsregeln.nummerAus("VH-EG-2026-11-23"));
        assertEquals(Optional.empty(), Vertragsregeln.nummerAus(null));
    }

    @Test
    void naechsteNummerIstGlobalFortlaufend() {
        assertEquals(1L, Vertragsregeln.naechsteNummer(List.of()));
        assertEquals(4L, Vertragsregeln.naechsteNummer(List.of("VH-EG-1", "HH-Lager-3", "VH-DG-2")));
        assertEquals(1L, Vertragsregeln.naechsteNummer(List.of("VH-EG-2026-11-23")));
    }

    @Test
    void vertragszeitenTeilenSichKeinenTag() {
        LocalDate januar = LocalDate.of(2026, 1, 1);
        LocalDate mitte = LocalDate.of(2026, 6, 30);
        LocalDate danach = LocalDate.of(2026, 7, 1);
        LocalDate ende = LocalDate.of(2026, 12, 31);
        assertTrue(Vertragsregeln.ueberschneidet(januar, mitte, mitte, ende));
        assertFalse(Vertragsregeln.ueberschneidet(januar, mitte, danach, ende));
    }

    @Test
    void vorauszahlungNurInJahrenDerVertragszeit() {
        LocalDate beginn = LocalDate.of(2026, 6, 1);
        LocalDate ende = LocalDate.of(2027, 3, 31);
        assertTrue(Vertragsregeln.jahrSchneidetVertragszeit(2026, beginn, ende));
        assertTrue(Vertragsregeln.jahrSchneidetVertragszeit(2027, beginn, ende));
        assertFalse(Vertragsregeln.jahrSchneidetVertragszeit(2025, beginn, ende));
        assertFalse(Vertragsregeln.jahrSchneidetVertragszeit(2028, beginn, ende));
    }
}
