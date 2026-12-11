package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

class AbrechnungPdfTest {
    @Test
    void deckblattEnthaeltTitelSummenUndNachzahlung() throws IOException {
        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        daten.erfasse(
                "Wasserkosten HH",
                "HH-1.OG-1",
                "Anna Test",
                "HH · 1. OG",
                "Wohnfläche",
                new BigDecimal("44.39"),
                365,
                new BigDecimal("128.73"),
                365,
                new BigDecimal("100.00"),
                new BigDecimal("40.00"),
                new BigDecimal("40.00"),
                BigDecimal.ONE,
                new BigDecimal("40.00"));
        Abrechnungsdaten.Vertrag vertrag = daten.getVertraege().get(0);
        vertrag.setVorauszahlung(new BigDecimal("25.00"));
        vertrag.uebernehmeStammdaten(stammdaten(
                "HH-1.OG-1", 2L, 7L, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31), new BigDecimal("44.39")));

        assertEquals(0, AbrechnungPdf.summeUmlagen(daten).compareTo(new BigDecimal("100.00")));
        assertEquals(0, AbrechnungPdf.summeVorauszahlungen(daten).compareTo(new BigDecimal("25.00")));
        assertEquals(0, AbrechnungPdf.summeUmgelegt(daten).compareTo(new BigDecimal("40.00")));
        assertEquals("Nachzahlung", AbrechnungPdf.differenzTitel(new BigDecimal("-15.00")));
        assertEquals("Gutschrift", AbrechnungPdf.differenzTitel(BigDecimal.ZERO));
        assertEquals(0, vertrag.summeFinalerKostenanteile().compareTo(new BigDecimal("40.00")));
        assertEquals(0, vertrag.saldo().compareTo(new BigDecimal("15.00")));
        assertEquals("Nachforderung", vertrag.ergebnis());

        byte[] pdf = AbrechnungPdf.erzeugen(daten, "Burgstraße 37");
        assertTrue(pdf.length > 100);
        try (PDDocument dokument = Loader.loadPDF(pdf)) {
            assertEquals(1, dokument.getNumberOfPages());
            PDRectangle mediaBox = dokument.getPage(0).getMediaBox();
            assertTrue(
                    mediaBox.getWidth() > mediaBox.getHeight(),
                    "Deckblatt muss A4-Querformat sein");
            assertEquals(PDRectangle.A4.getHeight(), mediaBox.getWidth(), 0.01f);
            assertEquals(PDRectangle.A4.getWidth(), mediaBox.getHeight(), 0.01f);
            String text = new PDFTextStripper().getText(dokument);
            assertTrue(text.contains("Gesamtergebnis"));
            assertTrue(text.contains("BETRIEBSKOSTENABRECHNUNG"));
            assertTrue(text.contains("2025"));
            assertTrue(text.contains("ABRECHNUNGSZEITRAUM"));
            assertTrue(text.contains("01.01.2025"));
            assertTrue(text.contains("31.12.2025"));
            assertTrue(text.contains("Burgstraße 37"));
            assertTrue(text.contains("Betriebskosten"));
            assertTrue(text.contains("Vorauszahlungen"));
            assertTrue(text.contains("Umgelegt"));
            assertTrue(text.contains("Nachzahlung"));
            assertTrue(text.contains("Abrechnung je Mietverhältnis"));
            assertTrue(text.contains("Mieteinheit"));
            assertTrue(text.contains("Mieter"));
            assertTrue(text.contains("Kostenanteil"));
            assertTrue(text.contains("Saldo"));
            assertTrue(text.contains("Ergebnis"));
            assertTrue(text.contains("Anna Test"));
            assertTrue(text.contains("Nachforderung"));
            assertTrue(text.contains("01  /  Gesamtergebnis"));
            assertTrue(text.contains("100,00"));
            assertTrue(text.contains("25,00"));
            assertTrue(text.contains("40,00"));
            assertTrue(text.contains("15,00"));
            assertTrue(text.contains("EUR"));
        }
    }

    @Test
    void direkteKostenErhoehenBetriebskostenUmgelegtUndKostenanteil() throws IOException {
        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        daten.erfasse(
                "Direkte Kosten",
                "VH-EG-1",
                "Clara Direkt",
                "VH · EG",
                "direkt",
                BigDecimal.ONE,
                365,
                BigDecimal.ONE,
                365,
                new BigDecimal("50.00"),
                new BigDecimal("50.00"),
                new BigDecimal("50.00"),
                BigDecimal.ONE,
                new BigDecimal("50.00"));
        Abrechnungsdaten.Vertrag vertrag = daten.getVertraege().get(0);
        vertrag.setVorauszahlung(new BigDecimal("20.00"));

        assertEquals(0, AbrechnungPdf.summeUmlagen(daten).compareTo(new BigDecimal("50.00")));
        assertEquals(0, AbrechnungPdf.summeUmgelegt(daten).compareTo(new BigDecimal("50.00")));
        assertEquals(0, vertrag.summeFinalerKostenanteile().compareTo(new BigDecimal("50.00")));
        assertEquals(0, vertrag.saldo().compareTo(new BigDecimal("30.00")));

        byte[] pdf = AbrechnungPdf.erzeugen(daten, "Burgstraße 37");
        try (PDDocument dokument = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(dokument);
            assertTrue(text.contains("50,00"));
            assertTrue(text.contains("30,00"));
            assertTrue(text.contains("Clara Direkt"));
            assertTrue(text.contains("Nachforderung"));
        }
    }

    @Test
    void differenzPositivIstGutschrift() throws IOException {
        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        daten.erfasse(
                "Allgemeinstrom",
                "VH-EG-1",
                "Bert Test",
                "VH · EG",
                "Wohnfläche",
                new BigDecimal("45.75"),
                365,
                new BigDecimal("508.18"),
                365,
                new BigDecimal("10.00"),
                new BigDecimal("5.00"),
                new BigDecimal("5.00"),
                BigDecimal.ONE,
                new BigDecimal("5.00"));
        daten.getVertraege().get(0).setVorauszahlung(new BigDecimal("20.00"));

        byte[] pdf = AbrechnungPdf.erzeugen(daten, "Burgstraße 37");
        try (PDDocument dokument = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(dokument);
            assertTrue(text.contains("Gutschrift"));
            assertTrue(text.contains("15,00"));
            assertTrue(text.contains("EUR"));
            // KPI Gutschrift (Vorauszahlung > Umgelegt); Zeile: Saldo 5-20 = -15 → Gutschrift
            assertTrue(text.contains("Bert Test"));
        }
    }

    @Test
    void tabelleSortiertWieBestandVertraegeUndBerechnetSaldo() throws IOException {
        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        // HH zuerst erfassen — Sortierung muss VH vor HH bringen
        daten.erfasse(
                "Wasserkosten HH",
                "HH-1.OG-1",
                "Anna HH",
                "HH · 1. OG",
                "Wohnfläche",
                new BigDecimal("44.39"),
                365,
                new BigDecimal("128.73"),
                365,
                new BigDecimal("100.00"),
                new BigDecimal("40.00"),
                new BigDecimal("40.00"),
                BigDecimal.ONE,
                new BigDecimal("40.00"));
        daten.erfasse(
                "Wasserkosten VH",
                "VH-EG-1",
                "Bert VH",
                "VH · EG",
                "Wohnfläche",
                new BigDecimal("45.75"),
                365,
                new BigDecimal("508.18"),
                365,
                new BigDecimal("80.00"),
                new BigDecimal("30.00"),
                new BigDecimal("30.00"),
                BigDecimal.ONE,
                new BigDecimal("30.00"));

        Abrechnungsdaten.Vertrag hh = daten.getVertraege().stream()
                .filter(v -> "HH-1.OG-1".equals(v.getMietvertragId()))
                .findFirst()
                .orElseThrow();
        Abrechnungsdaten.Vertrag vh = daten.getVertraege().stream()
                .filter(v -> "VH-EG-1".equals(v.getMietvertragId()))
                .findFirst()
                .orElseThrow();
        hh.setVorauszahlung(new BigDecimal("50.00"));
        vh.setVorauszahlung(new BigDecimal("10.00"));
        hh.uebernehmeStammdaten(stammdaten(
                "HH-1.OG-1", 2L, 7L, LocalDate.of(2024, 6, 1), LocalDate.of(2026, 12, 31), new BigDecimal("44.39")));
        vh.uebernehmeStammdaten(stammdaten(
                "VH-EG-1", 1L, 1L, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31), new BigDecimal("45.75")));

        assertEquals("VH-EG-1", daten.getVertraegeNachUebersicht().get(0).getMietvertragId());
        assertEquals("HH-1.OG-1", daten.getVertraegeNachUebersicht().get(1).getMietvertragId());
        assertEquals("Gutschrift", hh.ergebnis()); // 40 - 50 = -10
        assertEquals("Nachforderung", vh.ergebnis()); // 30 - 10 = 20

        String text;
        try (PDDocument dokument = Loader.loadPDF(AbrechnungPdf.erzeugen(daten, "Burgstraße 37"))) {
            text = new PDFTextStripper().getText(dokument);
        }
        assertTrue(text.contains("Abrechnung je Mietverhältnis"));
        assertTrue(text.contains("Bert VH"));
        assertTrue(text.contains("Anna HH"));
        assertTrue(text.contains("Nachforderung"));
        assertTrue(text.contains("Gutschrift"));
        assertTrue(text.indexOf("Bert VH") < text.indexOf("Anna HH"));
        assertTrue(text.contains("Summe"));
        assertTrue(text.contains("70,00")); // Kostenanteil 40+30
        assertTrue(text.contains("60,00")); // Vorauszahlung 50+10
        assertTrue(text.contains("10,00")); // Saldo (-10)+20
    }

    @Test
    void ergebnisLeerBeiSaldoNull() {
        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        daten.erfasse(
                "Wasserkosten HH",
                "HH-1.OG-1",
                "Anna Test",
                "HH · 1. OG",
                "Wohnfläche",
                new BigDecimal("44.39"),
                365,
                new BigDecimal("128.73"),
                365,
                new BigDecimal("40.00"),
                new BigDecimal("40.00"),
                new BigDecimal("40.00"),
                BigDecimal.ONE,
                new BigDecimal("40.00"));
        daten.getVertraege().get(0).setVorauszahlung(new BigDecimal("40.00"));
        assertEquals(0, daten.getVertraege().get(0).saldo().compareTo(BigDecimal.ZERO));
        assertEquals("", daten.getVertraege().get(0).ergebnis());
    }

    /** Hilfsobjekt nur für Stammdaten (Von/Bis/Wohnfläche/Sortierschlüssel). */
    private static Mietvertrag stammdaten(
            String id,
            long gebaeudeId,
            long mieteinheitId,
            LocalDate von,
            LocalDate bis,
            BigDecimal wohnflaeche) {
        Gebaeude gebaeude = new Gebaeude();
        gebaeude.id = gebaeudeId;
        Mieteinheit einheit = new Mieteinheit();
        einheit.id = mieteinheitId;
        einheit.gebaeude = gebaeude;
        einheit.wohnflaeche = wohnflaeche;
        Mietvertrag vertrag = new Mietvertrag();
        vertrag.id = id;
        vertrag.mieteinheit = einheit;
        vertrag.vertragsbeginn = von;
        vertrag.vertragsende = bis;
        return vertrag;
    }
}
