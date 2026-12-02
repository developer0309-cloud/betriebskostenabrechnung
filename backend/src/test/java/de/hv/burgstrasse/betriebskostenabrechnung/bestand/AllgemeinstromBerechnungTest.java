package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AllgemeinstromBerechnungTest {
    @Inject
    AllgemeinstromBerechnung berechnung;

    @Inject
    AbrechnungErstellenService erstellenService;

    @Test
    void katalognameIstAllgemeinstrom() {
        assertEquals("Allgemeinstrom", AllgemeinstromBerechnung.KOSTENART_NAME);
    }

    @Test
    void berechnenSchreibtInsProtokoll() {
        Protokoll protokoll = new Protokoll();
        berechnung.berechnen(2025, protokoll);
        String text = protokoll.text();
        assertTrue(text.contains("Kalenderjahr 2025 — Berechnung Allgemeinstrom"));
        assertTrue(text.contains("Zeitraum:"));
        assertTrue(text.contains("Jahresdauer: 365 Tage"));
        assertTrue(text.contains("Allgemeinstrom Belegbetrag:"));
    }

    @Test
    void erstellenEnthaeltAllgemeinstromImProtokoll() {
        AbrechnungErstellenService.Ergebnis ergebnis = erstellenService.erstellen(2026);
        assertEquals(AbrechnungErstellenStatus.OK, ergebnis.status());
        String protokoll = AbrechnungErstellenService.textAusBase64(ergebnis.protokolldatei());
        assertTrue(protokoll.contains("Kalenderjahr 2026 — Berechnung Allgemeinstrom"));
        assertTrue(protokoll.contains("Jahresdauer: 365 Tage"));
    }

    @Test
    void jahresdauerIst365Oder366() {
        assertEquals(365, berechnung.jahresdauer(2025).tage());
        assertEquals(366, berechnung.jahresdauer(2024).tage());
    }

    @Test
    @TestTransaction
    void keinBelegErgibtNullBetragUndProtokollzeile() {
        Protokoll protokoll = new Protokoll();
        assertEquals(0, berechnung.belegbetrag(1999, protokoll).compareTo(BigDecimal.ZERO));
        assertTrue(protokoll.text().contains("kein Beleg für Kostenart Allgemeinstrom"));
    }

    @Test
    @TestTransaction
    void einzelnerBelegWirdUebernommenUndProtokolliert() {
        Beleg angelegt = beleg(2025, "42.50");
        Protokoll protokoll = new Protokoll();
        assertEquals(0, berechnung.belegbetrag(2025, protokoll).compareTo(new BigDecimal("42.50")));
        assertTrue(protokoll.text().contains("einzelner Beleg id=" + angelegt.id));
        assertTrue(protokoll.text().contains("42.50 EUR"));
    }

    @Test
    @TestTransaction
    void mehrereBelegeWerdenSummiertUndProtokolliert() {
        beleg(2025, "10.00");
        beleg(2025, "5.50");
        Protokoll protokoll = new Protokoll();
        assertEquals(0, berechnung.belegbetrag(2025, protokoll).compareTo(new BigDecimal("15.50")));
        assertTrue(protokoll.text().contains("Summe aus 2 Belegen"));
        assertTrue(protokoll.text().contains("15.50 EUR"));
    }

    private static Beleg beleg(int jahr, String betrag) {
        Beleg beleg = new Beleg();
        beleg.abrechnungsjahr = Abrechnungsjahr.findById(jahr);
        beleg.betrag = new BigDecimal(betrag);
        beleg.kostenart = Kostenart.findById(AllgemeinstromBerechnung.KOSTENART_NAME);
        beleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        beleg.persist();
        return beleg;
    }
}
