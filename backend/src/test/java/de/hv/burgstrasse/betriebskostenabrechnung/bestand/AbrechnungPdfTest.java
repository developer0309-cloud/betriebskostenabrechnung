package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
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
        daten.getVertraege().get(0).setVorauszahlung(new BigDecimal("25.00"));

        assertEquals(0, AbrechnungPdf.summeUmlagen(daten).compareTo(new BigDecimal("100.00")));
        assertEquals(0, AbrechnungPdf.summeVorauszahlungen(daten).compareTo(new BigDecimal("25.00")));
        assertEquals(0, AbrechnungPdf.summeUmgelegt(daten).compareTo(new BigDecimal("40.00")));
        assertEquals("Nachzahlung", AbrechnungPdf.differenzTitel(new BigDecimal("-15.00")));
        assertEquals("Gutschrift", AbrechnungPdf.differenzTitel(BigDecimal.ZERO));

        byte[] pdf = AbrechnungPdf.erzeugen(daten, "Burgstraße 37");
        assertTrue(pdf.length > 100);
        try (PDDocument dokument = Loader.loadPDF(pdf)) {
            assertEquals(1, dokument.getNumberOfPages());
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
            assertTrue(text.contains("01  /  Gesamtergebnis"));
            assertTrue(text.contains("100,00"));
            assertTrue(text.contains("25,00"));
            assertTrue(text.contains("40,00"));
            assertTrue(text.contains("15,00"));
            assertTrue(text.contains("EUR"));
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
            assertTrue(text.contains("15,00 EUR"));
        }
    }
}
