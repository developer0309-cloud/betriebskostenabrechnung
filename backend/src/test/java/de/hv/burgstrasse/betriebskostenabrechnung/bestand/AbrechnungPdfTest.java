package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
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
        vertrag.setMieterKuerzel(Abrechnungsdaten.personKuerzel("Anna", "Test"));
        vertrag.uebernehmeStammdaten(stammdaten(
                "HH-1.OG-1",
                2L,
                7L,
                "1. OG",
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 12, 31),
                new BigDecimal("44.39"),
                person(Anrede.HERR, "Bert", "Schmidt"),
                person(Anrede.FRAU, "Anna", "Test"),
                person(null, "Clara", "Meier")));

        assertEquals(0, AbrechnungPdf.summeUmlagen(daten).compareTo(new BigDecimal("100.00")));
        assertEquals(0, AbrechnungPdf.summeVorauszahlungen(daten).compareTo(new BigDecimal("25.00")));
        assertEquals(0, AbrechnungPdf.summeUmgelegt(daten).compareTo(new BigDecimal("40.00")));
        assertEquals(0, AbrechnungPdf.summeNachzahlungen(daten).compareTo(new BigDecimal("15.00")));
        assertEquals(0, AbrechnungPdf.summeGutschriften(daten).compareTo(BigDecimal.ZERO));
        // Betriebskosten 100 − VZ 25 − NZ 15 + GS 0 = 60
        assertEquals(
                0,
                AbrechnungPdf.summeOffeneBetriebskosten(daten).compareTo(new BigDecimal("60.00")));
        assertEquals(
                0, AbrechnungPdf.umgelegteBetriebskosten(daten).compareTo(new BigDecimal("40.00")));
        assertEquals(0, AbrechnungPdf.nettoNachzahlung(daten).compareTo(new BigDecimal("15.00")));
        assertEquals(0, AbrechnungPdf.kontrollDifferenz(daten).compareTo(BigDecimal.ZERO));
        assertEquals("Nachzahlung", AbrechnungPdf.differenzTitel(new BigDecimal("-15.00")));
        assertEquals("Gutschrift", AbrechnungPdf.differenzTitel(BigDecimal.ZERO));
        assertEquals(0, vertrag.summeFinalerKostenanteile().compareTo(new BigDecimal("40.00")));
        assertEquals(0, vertrag.saldo().compareTo(new BigDecimal("15.00")));
        assertEquals("Nachzahlung", vertrag.ergebnis());

        LocalDate erstelltAm = LocalDate.of(2026, 12, 14);
        byte[] pdf = AbrechnungPdf.erzeugen(daten, "Burgstraße 37", "0.7.0", erstelltAm);
        assertTrue(pdf.length > 100);
        try (PDDocument dokument = Loader.loadPDF(pdf)) {
            // Titelseite + 3 Übersicht + Anschreiben + Einzelabrechnung + Mieter-Erläuterung
            assertTrue(dokument.getNumberOfPages() >= 7);
            PDRectangle titel = dokument.getPage(0).getMediaBox();
            assertTrue(
                    titel.getHeight() > titel.getWidth(),
                    "Titelseite muss A4-Hochformat sein");
            assertEquals(PDRectangle.A4.getWidth(), titel.getWidth(), 0.01f);
            assertEquals(PDRectangle.A4.getHeight(), titel.getHeight(), 0.01f);
            PDRectangle mediaBox = dokument.getPage(1).getMediaBox();
            assertTrue(
                    mediaBox.getWidth() > mediaBox.getHeight(),
                    "01 Gesamtergebnis muss A4-Querformat sein");
            assertEquals(PDRectangle.A4.getHeight(), mediaBox.getWidth(), 0.01f);
            assertEquals(PDRectangle.A4.getWidth(), mediaBox.getHeight(), 0.01f);
            PDRectangle seite2 = dokument.getPage(2).getMediaBox();
            assertTrue(
                    seite2.getWidth() > seite2.getHeight(),
                    "Kostenverteilung muss A4-Querformat sein");
            assertEquals(PDRectangle.A4.getHeight(), seite2.getWidth(), 0.01f);
            assertEquals(PDRectangle.A4.getWidth(), seite2.getHeight(), 0.01f);
            PDRectangle seite3 = dokument.getPage(3).getMediaBox();
            assertTrue(
                    seite3.getWidth() > seite3.getHeight(),
                    "Prüfungen muss A4-Querformat sein");
            assertEquals(PDRectangle.A4.getHeight(), seite3.getWidth(), 0.01f);
            assertEquals(PDRectangle.A4.getWidth(), seite3.getHeight(), 0.01f);
            PDRectangle anschreiben = dokument.getPage(4).getMediaBox();
            assertTrue(
                    anschreiben.getHeight() > anschreiben.getWidth(),
                    "Anschreiben muss A4-Hochformat sein");
            assertEquals(PDRectangle.A4.getWidth(), anschreiben.getWidth(), 0.01f);
            assertEquals(PDRectangle.A4.getHeight(), anschreiben.getHeight(), 0.01f);
            int einzelIndex = ersteQuerformatSeite(dokument, 4);
            assertTrue(einzelIndex > 4, "Nach Anschreiben muss eine Querformat-Einzelabrechnung folgen");
            PDRectangle einzelSeite = dokument.getPage(einzelIndex).getMediaBox();
            assertTrue(
                    einzelSeite.getWidth() > einzelSeite.getHeight(),
                    "Einzelabrechnung muss A4-Querformat sein");
            assertEquals(PDRectangle.A4.getHeight(), einzelSeite.getWidth(), 0.01f);
            assertEquals(PDRectangle.A4.getWidth(), einzelSeite.getHeight(), 0.01f);
            String text = new PDFTextStripper().getText(dokument);
            assertTrue(text.contains("Titelseite"));
            assertTrue(text.contains("01 Gesamtergebnis"));
            assertTrue(text.contains("02 Kostenverteilung"));
            assertTrue(text.contains("03 Prüfungen"));
            assertTrue(text.contains("03  /  Prüfungen"));
            assertTrue(text.contains("Einzelabrechnung"));
            assertTrue(text.contains("Version 0.7.0"));
            assertTrue(text.contains("14.12.2026"));
            assertTrue(text.contains("Christine Weiler"));
            assertTrue(text.contains("Postfach 1213"));
            assertTrue(text.contains("61102 Bad Vilbel"));
            assertTrue(text.contains("info@hv-burgstrasse.de"));
            assertTrue(text.contains("Burgstrasse 37"));
            assertTrue(text.contains("60316 Frankfurt am Main"));
            assertTrue(text.contains("Bad Vilbel, 14.12.2026"));
            assertTrue(text.contains("Betriebs-/Nebenkostenabrechnung für das Jahr 2025"));
            assertTrue(text.contains("60316 Frankfurt/M., Burgstraße 37, Hinterhaus, 1. OG"));
            assertTrue(text.contains("Erläuterung für Mieter"));
            assertTrue(text.contains("Wie Ihr Kostenanteil berechnet wird"));
            assertTrue(text.contains("Korrekturfaktor"));
            assertTrue(text.contains("unterschiedliche Umlageschlüssel"));
            PDFTextStripper titelStripper = new PDFTextStripper();
            titelStripper.setStartPage(1);
            titelStripper.setEndPage(1);
            String textTitel = titelStripper.getText(dokument);
            assertTrue(textTitel.contains("Betriebskostenabrechnung"));
            assertTrue(textTitel.contains("2025"));
            assertTrue(textTitel.contains("Burgstraße 37"));
            assertTrue(textTitel.contains("60316 Frankfurt am Main"));
            assertTrue(textTitel.contains("Christine Weiler"));
            assertTrue(textTitel.contains("info@hv-burgstrasse.de"));
            assertTrue(textTitel.contains("OBJEKT"));
            assertTrue(textTitel.contains("Titelseite"));
            PDRectangle erklaerung = dokument.getPage(dokument.getNumberOfPages() - 1).getMediaBox();
            assertTrue(
                    erklaerung.getHeight() > erklaerung.getWidth(),
                    "Mieter-Erläuterung muss A4-Hochformat sein");
            assertEquals(PDRectangle.A4.getWidth(), erklaerung.getWidth(), 0.01f);
            assertEquals(PDRectangle.A4.getHeight(), erklaerung.getHeight(), 0.01f);
            PDFTextStripper anschreibenStripper = new PDFTextStripper();
            anschreibenStripper.setStartPage(5);
            anschreibenStripper.setEndPage(einzelIndex); // 1-basiert: bis vor Einzelabrechnung
            String textAnschreiben = anschreibenStripper.getText(dokument);
            assertTrue(textAnschreiben.contains("Anna Test"));
            assertTrue(textAnschreiben.contains("Burgstrasse 37"));
            assertTrue(textAnschreiben.contains("Bad Vilbel, 14.12.2026"));
            assertTrue(textAnschreiben.contains("Anschreiben"));
            assertTrue(
                    textAnschreiben.contains("E-Mail: info@hv-burgstrasse.de"),
                    "E-Mail: und Adresse müssen in einer Zeile stehen");
            assertTrue(textAnschreiben.contains("Betriebs-/Nebenkostenabrechnung für das Jahr 2025"));
            assertTrue(textAnschreiben.contains("60316 Frankfurt/M., Burgstraße 37, Hinterhaus, 1. OG"));
            assertTrue(textAnschreiben.contains("Sehr geehrte Frau Test,"));
            assertTrue(textAnschreiben.contains("sehr geehrter Herr Schmidt,"));
            assertTrue(textAnschreiben.contains("sehr geehrte/r Meier,"));
            assertTrue(
                    textAnschreiben.indexOf("Sehr geehrte Frau Test,")
                            < textAnschreiben.indexOf("sehr geehrter Herr Schmidt,"));
            assertTrue(
                    textAnschreiben.indexOf("sehr geehrter Herr Schmidt,")
                            < textAnschreiben.indexOf("sehr geehrte/r Meier,"));
            // Nachzahlung (VZ 25 < Kostenanteil 40) → nachzahlung.md
            assertTrue(textAnschreiben.contains("Nachzahlungsbetrag"));
            assertTrue(textAnschreiben.contains("Anteilige Betriebskosten"));
            assertTrue(textAnschreiben.contains("Geleistete Vorauszahlungen"));
            assertTrue(textAnschreiben.contains("40,00 EUR"));
            assertTrue(textAnschreiben.contains("25,00 EUR"));
            assertTrue(textAnschreiben.contains("15,00 EUR"));
            assertTrue(textAnschreiben.contains("28.12.2026")); // Erstelldatum + 14 Tage
            assertTrue(textAnschreiben.contains("Kontoinhaber: Christine Weiler"));
            assertTrue(textAnschreiben.contains("DE12 1234 1234 1234 12"));
            assertTrue(textAnschreiben.contains("Verwendungszweck: Betriebskostenabrechnung 2025"));
            assertTrue(textAnschreiben.contains("Ihre Vermieterin"));
            assertTrue(textAnschreiben.contains("Anlage:"));
            assertTrue(textAnschreiben.contains("Betriebskostenabrechnung 2025"));
            assertTrue(!textAnschreiben.contains("anbei erhalten Sie"));
            assertTrue(!textAnschreiben.contains("€"));
            PDFTextStripper einzelStripper = new PDFTextStripper();
            einzelStripper.setStartPage(einzelIndex + 1);
            einzelStripper.setEndPage(einzelIndex + 1);
            String textSeite4 = einzelStripper.getText(dokument);
            assertTrue(textSeite4.contains("Einzelabrechnung"));
            assertTrue(textSeite4.contains("ABRECHNUNGSZEITRAUM"));
            assertEquals(365, daten.getJahresdauer());
            assertTrue(textSeite4.contains("WOHNEINHEIT"));
            assertTrue(textSeite4.contains("MIETER"));
            assertTrue(textSeite4.contains("NUTZUNGSZEITRAUM"));
            assertTrue(textSeite4.contains("HH · 1. OG"));
            assertTrue(textSeite4.contains("Anna Test"));
            assertTrue(textSeite4.contains("01.01.2025"));
            assertTrue(textSeite4.contains("31.12.2025"));
            assertTrue(textSeite4.contains("(365 Tage)")); // Abrechnungszeitraumdauer und Nutzungszeitraum
            AbrechnungPdf.Nutzungsdauer nutzung =
                    AbrechnungPdf.nutzungsdauer(vertrag, daten.getZeitraum());
            assertEquals(LocalDate.of(2025, 1, 1), nutzung.von());
            assertEquals(LocalDate.of(2025, 12, 31), nutzung.bis());
            assertEquals(365, nutzung.tage());
            assertTrue(textSeite4.contains("Kostenarten"));
            assertTrue(textSeite4.contains("Betrag"));
            assertTrue(textSeite4.contains("Schlüssel"));
            assertTrue(textSeite4.contains("Bezugsgröße"));
            assertTrue(textSeite4.contains("Gesamtbezugsgröße"));
            assertTrue(textSeite4.contains("Kostenteil (unkorrigiert)"));
            assertTrue(textSeite4.contains("Korrekturfaktor"));
            assertTrue(textSeite4.contains("Kostenanteil"));
            assertTrue(textSeite4.contains("Wasserkosten HH"));
            assertTrue(textSeite4.contains("Wohnfläche"));
            assertTrue(textSeite4.contains("100,00"));
            assertTrue(textSeite4.contains("44,39"));
            assertTrue(textSeite4.contains("128,7300000"));
            assertEquals(
                    "128,7300000",
                    AbrechnungPdf.formatGesamtbezugsgröße(new BigDecimal("128.73")));
            assertEquals(
                    "0,0000000", AbrechnungPdf.formatGesamtbezugsgröße(BigDecimal.ZERO));
            assertTrue(textSeite4.contains("40,00"));
            assertTrue(textSeite4.contains("Summe"));
            assertTrue(textSeite4.contains("Vorauszahlungen"));
            assertTrue(textSeite4.contains("25,00"));
            assertTrue(textSeite4.contains("15,00")); // |25 − 40|
            assertTrue(textSeite4.contains("Nachzahlung")); // VZ − Kostenanteil < 0
            assertEquals(
                    0,
                    AbrechnungPdf.differenzBetrag(new BigDecimal("25.00"), new BigDecimal("40.00"))
                            .compareTo(new BigDecimal("-15.00")));
            assertEquals(1, AbrechnungPdf.kostenartenDesVertrags(vertrag).size());
            assertEquals(
                    0,
                    vertrag.summeFinalerKostenanteile().compareTo(new BigDecimal("40.00")));
            PDFTextStripper pruefungenStripper = new PDFTextStripper();
            pruefungenStripper.setStartPage(4);
            pruefungenStripper.setEndPage(4);
            String textSeite3 = pruefungenStripper.getText(dokument);
            assertTrue(textSeite3.contains("Betriebskosten"));
            assertTrue(textSeite3.contains("Vorauszahlungen"));
            assertTrue(textSeite3.contains("Nachzahlungen"));
            assertTrue(textSeite3.contains("Gutschriften"));
            assertTrue(textSeite3.contains("Offene Betriebskosten"));
            assertTrue(textSeite3.contains("Rechnerische Abstimmung"));
            assertTrue(textSeite3.contains("01  Kostenverteilung"));
            assertTrue(textSeite3.contains("02  Abrechnungssaldo"));
            assertTrue(textSeite3.contains("03  Kontrollrechnung"));
            assertTrue(textSeite3.contains("Umgelegte Betriebskosten"));
            assertTrue(textSeite3.contains("Netto-Nachzahlung"));
            assertTrue(textSeite3.contains("Differenz"));
            assertTrue(textSeite3.contains("Abzüglich offene Betriebskosten"));
            assertTrue(textSeite3.contains("Abzüglich Gutschriften"));
            assertTrue(textSeite3.contains("Kontrollrechnung bestätigt"));
            assertTrue(textSeite3.contains("100,00"));
            assertTrue(textSeite3.contains("25,00"));
            assertTrue(textSeite3.contains("15,00"));
            assertTrue(textSeite3.contains("60,00"));
            assertTrue(textSeite3.contains("40,00"));
            assertTrue(textSeite3.contains("0,00"));
            assertTrue(textSeite3.contains("EUR"));
            assertTrue(textSeite3.indexOf("Betriebskosten") < textSeite3.indexOf("Vorauszahlungen"));
            assertTrue(textSeite3.indexOf("Vorauszahlungen") < textSeite3.indexOf("Nachzahlungen"));
            assertTrue(textSeite3.indexOf("Nachzahlungen") < textSeite3.indexOf("Gutschriften"));
            assertTrue(textSeite3.indexOf("Gutschriften") < textSeite3.indexOf("Offene Betriebskosten"));
            assertTrue(textSeite3.indexOf("Rechnerische Abstimmung") < textSeite3.indexOf("Kontrollrechnung"));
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
            assertTrue(text.contains("Nachzahlung"));
            assertTrue(text.contains("01  /  Gesamtergebnis"));
            assertTrue(text.contains("02  /  Kostenverteilung"));
            assertTrue(text.contains("Kostenart"));
            assertTrue(text.contains("Gesamt"));
            assertTrue(text.contains("Wasserkosten HH"));
            assertTrue(text.contains("1. OG ATT"));
            assertTrue(text.contains("100,00"));
            assertTrue(text.contains("25,00"));
            assertTrue(text.contains("40,00"));
            assertTrue(text.contains("15,00"));
            assertTrue(text.contains("EUR"));
            assertEquals(
                    List.of("Wasserkosten HH"), AbrechnungPdf.kostenartenDerVertraege(daten));
            assertEquals(
                    0,
                    AbrechnungPdf.belegkostenJeKostenart(daten, "Wasserkosten HH")
                            .compareTo(new BigDecimal("100.00")));
            assertEquals(
                    0,
                    AbrechnungPdf.umgelegtJeKostenart(daten.getVertraegeNachUebersicht(), "Wasserkosten HH")
                            .compareTo(new BigDecimal("40.00")));
            assertEquals("1. OG ATT", vertrag.kostenverteilungSpaltenkopf());
            PDFTextStripper kostenverteilungStripper = new PDFTextStripper();
            kostenverteilungStripper.setStartPage(3);
            kostenverteilungStripper.setEndPage(3);
            String textSeite2 = kostenverteilungStripper.getText(dokument);
            assertTrue(textSeite2.contains("Umgelegt"));
            assertTrue(textSeite2.contains("Saldo"));
            assertTrue(textSeite2.indexOf("Gesamt") < textSeite2.indexOf("Umgelegt"));
            assertTrue(textSeite2.indexOf("Umgelegt") < textSeite2.indexOf("Saldo"));
            assertTrue(textSeite2.contains("0,00")); // Wasserkosten HH: Saldo nach Umlage = 0
            assertEquals(
                    0,
                    AbrechnungPdf.saldoJeKostenart(
                                    WasserkostenHhBerechnung.KOSTENART_NAME,
                                    new BigDecimal("100.00"),
                                    new BigDecimal("40.00"))
                            .compareTo(BigDecimal.ZERO));
        }
    }

    @Test
    void abwasserkostenHhSaldoIstNachUmlageNull() throws IOException {
        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        daten.erfasse(
                AbwasserkostenHhBerechnung.KOSTENART_NAME,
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
        vertrag.setMieterKuerzel(Abrechnungsdaten.personKuerzel("Anna", "Test"));
        vertrag.uebernehmeStammdaten(stammdaten(
                "HH-1.OG-1",
                2L,
                7L,
                "1. OG",
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 12, 31),
                new BigDecimal("44.39")));

        assertEquals(
                0,
                AbrechnungPdf.belegkostenJeKostenart(daten, AbwasserkostenHhBerechnung.KOSTENART_NAME)
                        .compareTo(new BigDecimal("100.00")));
        assertEquals(
                0,
                AbrechnungPdf.umgelegtJeKostenart(
                                daten.getVertraegeNachUebersicht(),
                                AbwasserkostenHhBerechnung.KOSTENART_NAME)
                        .compareTo(new BigDecimal("40.00")));
        assertEquals(
                0,
                AbrechnungPdf.saldoJeKostenart(
                                AbwasserkostenHhBerechnung.KOSTENART_NAME,
                                new BigDecimal("100.00"),
                                new BigDecimal("40.00"))
                        .compareTo(BigDecimal.ZERO));
        assertEquals(
                0,
                AbrechnungPdf.saldoJeKostenart(
                                "Abwasserkosten VH",
                                new BigDecimal("100.00"),
                                new BigDecimal("40.00"))
                        .compareTo(new BigDecimal("60.00")));

        try (PDDocument dokument = Loader.loadPDF(AbrechnungPdf.erzeugen(daten, "Burgstraße 37"))) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setStartPage(3);
            stripper.setEndPage(3);
            String textSeite2 = stripper.getText(dokument);
            assertTrue(textSeite2.contains("Abwasserkosten HH"));
            assertTrue(textSeite2.contains("100,00"));
            assertTrue(textSeite2.contains("40,00"));
            assertTrue(textSeite2.contains("0,00"));
            assertTrue(!textSeite2.contains("60,00"));
        }
    }

    @Test
    void kostenverteilungSortiertKostenartenCaseInsensitive() throws IOException {
        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        daten.erfasse(
                "Wasserkosten VH",
                "VH-EG-1",
                "Bert",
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
        daten.erfasse(
                "allgemeinstrom",
                "VH-EG-1",
                "Bert",
                "VH · EG",
                "Wohnfläche",
                new BigDecimal("45.75"),
                365,
                new BigDecimal("508.18"),
                365,
                new BigDecimal("20.00"),
                new BigDecimal("20.00"),
                new BigDecimal("20.00"),
                BigDecimal.ONE,
                new BigDecimal("20.00"));
        daten.erfasse(
                "Grundsteuer",
                "VH-EG-1",
                "Bert",
                "VH · EG",
                "Wohnfläche",
                new BigDecimal("45.75"),
                365,
                new BigDecimal("508.18"),
                365,
                new BigDecimal("50.00"),
                new BigDecimal("50.00"),
                new BigDecimal("50.00"),
                BigDecimal.ONE,
                new BigDecimal("50.00"));
        Abrechnungsdaten.Vertrag vertrag = daten.getVertraege().get(0);
        vertrag.setMieterKuerzel(Abrechnungsdaten.personKuerzel("Bert", "Wasser"));
        vertrag.uebernehmeStammdaten(stammdaten(
                "VH-EG-1",
                1L,
                1L,
                "EG",
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 12, 31),
                new BigDecimal("45.75")));

        assertEquals(
                List.of("allgemeinstrom", "Grundsteuer", "Wasserkosten VH"),
                AbrechnungPdf.kostenartenDerVertraege(daten));
        assertEquals("EG BWR", vertrag.kostenverteilungSpaltenkopf());

        String text;
        try (PDDocument dokument = Loader.loadPDF(AbrechnungPdf.erzeugen(daten, "Burgstraße 37"))) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setStartPage(3);
            stripper.setEndPage(3);
            text = stripper.getText(dokument);
        }
        assertTrue(text.contains("02 Kostenverteilung"));
        assertTrue(text.contains("Gesamt"));
        assertTrue(text.contains("Umgelegt"));
        assertTrue(text.contains("Saldo"));
        assertTrue(text.indexOf("Gesamt") < text.indexOf("Umgelegt"));
        assertTrue(text.indexOf("Umgelegt") < text.indexOf("Saldo"));
        assertTrue(text.contains("EG BWR"));
        assertTrue(text.indexOf("allgemeinstrom") < text.indexOf("Grundsteuer"));
        assertTrue(text.indexOf("Grundsteuer") < text.indexOf("Wasserkosten VH"));
        assertTrue(text.contains("80,00"));
        assertTrue(text.contains("20,00"));
        assertTrue(text.contains("50,00"));
        assertTrue(text.contains("150,00")); // Summenzeile Belegkosten (Gesamt)
        assertTrue(text.contains("100,00")); // Summenzeile Umgelegt / MV 30+20+50
        assertTrue(text.contains("50,00")); // Saldo-Zeilen 80-30, 20-20, 50-50 → Summe 50
        assertEquals(
                0,
                AbrechnungPdf.umgelegtJeKostenart(daten.getVertraegeNachUebersicht(), "Wasserkosten VH")
                        .compareTo(new BigDecimal("30.00")));
    }

    @Test
    void mieterKuerzelBildetPersonenUndKommaListe() {
        assertEquals("ABE", Abrechnungsdaten.personKuerzel("Anna", "Beste"));
        assertEquals("ATT", Abrechnungsdaten.personKuerzel("Anna", "Test"));
        assertEquals("CMR", Abrechnungsdaten.personKuerzel("Clara", "Muster"));
        Mieter mieter = new Mieter();
        NatuerlichePerson a = new NatuerlichePerson();
        a.vorname = "Anna";
        a.nachname = "Beste";
        NatuerlichePerson c = new NatuerlichePerson();
        c.vorname = "Clara";
        c.nachname = "Muster";
        mieter.personen.add(a);
        mieter.personen.add(c);
        assertEquals("ABE, CMR", Abrechnungsdaten.mieterKuerzel(mieter));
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
            assertTrue(text.contains("Nachzahlung"));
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
        assertEquals(0, AbrechnungPdf.summeGutschriften(daten).compareTo(new BigDecimal("15.00")));
        assertEquals(0, AbrechnungPdf.summeNachzahlungen(daten).compareTo(BigDecimal.ZERO));
        // Betriebskosten 10 − VZ 20 − NZ 0 + GS 15 = 5
        assertEquals(
                0, AbrechnungPdf.summeOffeneBetriebskosten(daten).compareTo(new BigDecimal("5.00")));

        byte[] pdf = AbrechnungPdf.erzeugen(daten, "Burgstraße 37");
        try (PDDocument dokument = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(dokument);
            assertTrue(text.contains("Gutschrift"));
            assertTrue(text.contains("15,00"));
            assertTrue(text.contains("EUR"));
            // KPI Gutschrift (Vorauszahlung > Umgelegt); Zeile: Saldo 5-20 = -15 → Gutschrift
            assertTrue(text.contains("Bert Test"));
            PDFTextStripper pruefungenStripper = new PDFTextStripper();
            pruefungenStripper.setStartPage(4);
            pruefungenStripper.setEndPage(4);
            String textSeite3 = pruefungenStripper.getText(dokument);
            assertTrue(textSeite3.contains("Gutschriften"));
            assertTrue(textSeite3.contains("Offene Betriebskosten"));
            assertTrue(textSeite3.contains("15,00"));
            assertTrue(textSeite3.contains("5,00"));
            int einzelIndex = ersteQuerformatSeite(dokument, 4);
            PDFTextStripper einzelStripper = new PDFTextStripper();
            einzelStripper.setStartPage(einzelIndex + 1);
            einzelStripper.setEndPage(einzelIndex + 1);
            String textSeite4 = einzelStripper.getText(dokument);
            assertTrue(textSeite4.contains("Vorauszahlungen"));
            assertTrue(textSeite4.contains("Kostenanteil"));
            assertTrue(textSeite4.contains("20,00"));
            assertTrue(textSeite4.contains("5,00"));
            assertTrue(textSeite4.contains("15,00"));
            assertTrue(textSeite4.contains("Gutschrift")); // VZ − Kostenanteil > 0
            PDFTextStripper brief = new PDFTextStripper();
            brief.setStartPage(5);
            brief.setEndPage(einzelIndex);
            assertTrue(brief.getText(dokument).contains("Ihr Guthaben"));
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
                "HH-1.OG-1",
                2L,
                7L,
                "1. OG",
                LocalDate.of(2024, 6, 1),
                LocalDate.of(2026, 12, 31),
                new BigDecimal("44.39")));
        vh.uebernehmeStammdaten(stammdaten(
                "VH-EG-1",
                1L,
                1L,
                "EG",
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 12, 31),
                new BigDecimal("45.75")));

        assertEquals("VH-EG-1", daten.getVertraegeNachUebersicht().get(0).getMietvertragId());
        assertEquals("HH-1.OG-1", daten.getVertraegeNachUebersicht().get(1).getMietvertragId());
        assertEquals("Gutschrift", hh.ergebnis()); // 40 - 50 = -10
        assertEquals("Nachzahlung", vh.ergebnis()); // 30 - 10 = 20
        assertEquals(0, AbrechnungPdf.summeGutschriften(daten).compareTo(new BigDecimal("10.00")));
        assertEquals(0, AbrechnungPdf.summeNachzahlungen(daten).compareTo(new BigDecimal("20.00")));

        String text;
        try (PDDocument dokument = Loader.loadPDF(
                AbrechnungPdf.erzeugen(daten, "Burgstraße 37", "0.7.0", LocalDate.of(2026, 12, 14)))) {
            // Titelseite + 3 Übersicht + je Vertrag Anschreiben(+Folge)+Einzel + Erläuterung
            assertTrue(dokument.getNumberOfPages() >= 9);
            text = new PDFTextStripper().getText(dokument);
            assertTrue(text.contains("Version 0.7.0"));
            assertTrue(text.contains("14.12.2026"));
            assertTrue(text.contains("Erläuterung für Mieter"));
            assertTrue(text.contains("Christine Weiler"));
            assertTrue(text.contains("Burgstrasse 37"));
            assertTrue(text.contains("Titelseite"));
            int vhEinzel = ersteQuerformatSeite(dokument, 4);
            assertTrue(vhEinzel > 4);
            PDFTextStripper vhAnschreiben = new PDFTextStripper();
            vhAnschreiben.setStartPage(5);
            vhAnschreiben.setEndPage(vhEinzel);
            String textVhBrief = vhAnschreiben.getText(dokument);
            assertTrue(textVhBrief.contains("Bert VH"));
            assertTrue(textVhBrief.contains("Anschreiben"));
            assertTrue(dokument.getPage(4).getMediaBox().getHeight()
                    > dokument.getPage(4).getMediaBox().getWidth());
            PDFTextStripper vhStripper = new PDFTextStripper();
            vhStripper.setStartPage(vhEinzel + 1);
            vhStripper.setEndPage(vhEinzel + 1);
            String textVh = vhStripper.getText(dokument);
            assertTrue(textVh.contains("Einzelabrechnung"));
            assertTrue(textVh.contains("WOHNEINHEIT"));
            assertTrue(textVh.contains("VH · EG"));
            assertTrue(textVh.contains("Bert VH"));
            assertTrue(textVh.contains("01.01.2025"));
            assertTrue(textVh.contains("31.12.2025"));
            assertTrue(textVh.contains("(365 Tage)"));
            int hhEinzel = ersteQuerformatSeite(dokument, vhEinzel + 1);
            assertTrue(hhEinzel > vhEinzel);
            PDFTextStripper hhAnschreiben = new PDFTextStripper();
            hhAnschreiben.setStartPage(vhEinzel + 2);
            hhAnschreiben.setEndPage(hhEinzel);
            String textHhBrief = hhAnschreiben.getText(dokument);
            assertTrue(textHhBrief.contains("Anna HH"));
            assertTrue(textHhBrief.contains("Anschreiben"));
            PDFTextStripper hhStripper = new PDFTextStripper();
            hhStripper.setStartPage(hhEinzel + 1);
            hhStripper.setEndPage(hhEinzel + 1);
            String textHh = hhStripper.getText(dokument);
            assertTrue(textHh.contains("Einzelabrechnung"));
            assertTrue(textHh.contains("HH · 1. OG"));
            assertTrue(textHh.contains("Anna HH"));
            // Schnitt Abrechnungsjahr ∩ Vertrag: 01.01.2025–31.12.2025 (nicht Roh-Von/Bis)
            assertTrue(textHh.contains("01.01.2025"));
            assertTrue(textHh.contains("31.12.2025"));
            assertTrue(!textHh.contains("01.06.2024"));
            assertTrue(!textHh.contains("31.12.2026"));
            AbrechnungPdf.Nutzungsdauer hhNutzung =
                    AbrechnungPdf.nutzungsdauer(hh, daten.getZeitraum());
            assertEquals(LocalDate.of(2025, 1, 1), hhNutzung.von());
            assertEquals(LocalDate.of(2025, 12, 31), hhNutzung.bis());
            assertEquals(365, hhNutzung.tage());
            assertTrue(textHh.contains("(365 Tage)"));
        }
        assertTrue(text.contains("Abrechnung je Mietverhältnis"));
        assertTrue(text.contains("Bert VH"));
        assertTrue(text.contains("Anna HH"));
        assertTrue(text.contains("Nachzahlung"));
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

    /** Hilfsobjekt nur für Stammdaten (Von/Bis/Wohnfläche/Sortierschlüssel/Bezeichnung). */
    private static Mietvertrag stammdaten(
            String id,
            long gebaeudeId,
            long mieteinheitId,
            String bezeichnung,
            LocalDate von,
            LocalDate bis,
            BigDecimal wohnflaeche,
            NatuerlichePerson... personen) {
        Gebaeude gebaeude = new Gebaeude();
        gebaeude.id = gebaeudeId;
        gebaeude.beschreibung = gebaeudeId == 1L ? "Vorderhaus" : "Hinterhaus";
        Mieteinheit einheit = new Mieteinheit();
        einheit.id = mieteinheitId;
        einheit.bezeichnung = bezeichnung;
        einheit.gebaeude = gebaeude;
        einheit.wohnflaeche = wohnflaeche;
        Mietvertrag vertrag = new Mietvertrag();
        vertrag.id = id;
        vertrag.mieteinheit = einheit;
        vertrag.vertragsbeginn = von;
        vertrag.vertragsende = bis;
        if (personen != null && personen.length > 0) {
            Mieter mieter = new Mieter();
            mieter.personen = List.of(personen);
            vertrag.mieter = mieter;
        }
        return vertrag;
    }

    private static NatuerlichePerson person(Anrede anrede, String vorname, String nachname) {
        NatuerlichePerson person = new NatuerlichePerson();
        person.anrede = anrede;
        person.vorname = vorname;
        person.nachname = nachname;
        return person;
    }

    /** Erste A4-Querformat-Seite ab Index (0-basiert), sonst -1. */
    private static int ersteQuerformatSeite(PDDocument dokument, int abIndex) {
        for (int i = abIndex; i < dokument.getNumberOfPages(); i++) {
            PDRectangle box = dokument.getPage(i).getMediaBox();
            if (box.getWidth() > box.getHeight()) {
                return i;
            }
        }
        return -1;
    }
}
