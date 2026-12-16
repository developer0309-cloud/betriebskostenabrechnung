package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AbrechnungErstellenServiceTest {
    @Inject
    AbrechnungErstellenService service;

    @Test
    void erstellenOhneRelevanteVertraegeLiefertErrorMitProtokoll() {
        AbrechnungErstellenService.Ergebnis ergebnis = service.erstellen(2025);
        assertEquals(AbrechnungErstellenStatus.Error, ergebnis.status());
        assertNotNull(ergebnis.protokolldatei());
        assertNull(ergebnis.abrechnungsdatei());
        String protokoll = AbrechnungErstellenService.textAusBase64(ergebnis.protokolldatei());
        assertTrue(protokoll.contains("Abrechnung erstellen für Kalenderjahr 2025"));
        assertTrue(protokoll.contains("aktive Mietverträge im Abrechnungsjahrzeitraum"));
        assertTrue(protokoll.contains("Kalenderjahr 2025 — Berechnung Allgemeinstrom"));
        assertTrue(protokoll.contains("Jahresdauer:"));
        assertTrue(protokoll.contains("Allgemeinstrom Belegbetrag:"));
        assertTrue(protokoll.contains("Keine relevanten Mietverträge"));
        assertTrue(protokoll.contains("Fehler:"));
    }

    @Test
    void erstellenMitStubCallbackLiefertOkMitDeckblattPdfUndProtokollinhalt() throws Exception {
        AbrechnungErstellenService.Ergebnis ergebnis = service.erstellen(
                2025,
                (protokoll, aktive, daten) ->
                        protokoll.zeile("Kalenderjahr 2025 — Stub-Kostenartenlauf"));
        assertEquals(AbrechnungErstellenStatus.OK, ergebnis.status());
        assertNotNull(ergebnis.protokolldatei());
        assertNotNull(ergebnis.abrechnungsdatei());
        String protokoll = AbrechnungErstellenService.textAusBase64(ergebnis.protokolldatei());
        assertTrue(protokoll.contains("Abrechnung erstellen für Kalenderjahr 2025"));
        assertTrue(protokoll.contains("aktive Mietverträge im Abrechnungsjahrzeitraum"));
        assertTrue(protokoll.contains("Stub-Kostenartenlauf"));
        assertTrue(protokoll.contains("Abrechnung erfolgreich erstellt."));
        byte[] pdf = Base64.getDecoder().decode(ergebnis.abrechnungsdatei());
        assertTrue(new String(pdf, StandardCharsets.US_ASCII).startsWith("%PDF-"));
        try (org.apache.pdfbox.pdmodel.PDDocument dokument = org.apache.pdfbox.Loader.loadPDF(pdf)) {
            // Titelseite + 3 Übersicht + Erläuterung (ohne Einzelabrechnungen, Stub ohne Umlagen)
            assertTrue(dokument.getNumberOfPages() >= 5);
            String text = new org.apache.pdfbox.text.PDFTextStripper().getText(dokument);
            assertTrue(text.contains("Titelseite"));
            assertTrue(text.contains("01 Gesamtergebnis"));
            assertTrue(text.contains("02 Kostenverteilung"));
            assertTrue(text.contains("03 Prüfungen"));
            assertTrue(text.contains("BETRIEBSKOSTENABRECHNUNG"));
            assertTrue(text.contains("Burgstraße 37"));
            assertTrue(text.contains("01  /  Gesamtergebnis"));
            assertTrue(text.contains("02  /  Kostenverteilung"));
            assertTrue(text.contains("03  /  Prüfungen"));
            assertTrue(text.contains("Version "));
            assertTrue(text.contains("Erläuterung für Mieter"));
            assertTrue(text.contains("Wie Ihr Kostenanteil berechnet wird"));
            org.apache.pdfbox.text.PDFTextStripper seite3 =
                    new org.apache.pdfbox.text.PDFTextStripper();
            seite3.setStartPage(4);
            seite3.setEndPage(4);
            String textSeite3 = seite3.getText(dokument);
            assertTrue(textSeite3.contains("Betriebskosten"));
            assertTrue(textSeite3.contains("Vorauszahlungen"));
            assertTrue(textSeite3.contains("Nachzahlungen"));
            assertTrue(textSeite3.contains("Gutschriften"));
            assertTrue(textSeite3.contains("Offene Betriebskosten"));
            assertTrue(textSeite3.contains("Rechnerische Abstimmung"));
            assertTrue(textSeite3.contains("Kontrollrechnung"));
            assertTrue(textSeite3.contains("0,00"));
            assertTrue(textSeite3.contains("EUR"));
        }
    }

    @Test
    void erstellenBeiFehlerLiefertErrorOhnePdfMitFehlergrundImProtokoll() {
        AbrechnungErstellenService.Ergebnis ergebnis = service.erstellen(
                2025,
                (protokoll, aktive, daten) -> {
                    protokoll.zeile("Vor dem Fehler");
                    throw new IllegalStateException("Subroutine fehlgeschlagen");
                });
        assertEquals(AbrechnungErstellenStatus.Error, ergebnis.status());
        assertNull(ergebnis.abrechnungsdatei());
        String protokoll = AbrechnungErstellenService.textAusBase64(ergebnis.protokolldatei());
        assertTrue(protokoll.contains("Abrechnung erstellen für Kalenderjahr 2025"));
        assertTrue(protokoll.contains("aktive Mietverträge im Abrechnungsjahrzeitraum"));
        assertTrue(protokoll.contains("Vor dem Fehler"));
        assertTrue(protokoll.contains("Fehler: Subroutine fehlgeschlagen"));
    }

    @Test
    void ergebnisOkUndFehlerKodierenKonsistent() {
        AbrechnungErstellenService.Ergebnis ok = AbrechnungErstellenService.Ergebnis.ok("Hallo");
        assertEquals(AbrechnungErstellenStatus.OK, ok.status());
        assertEquals("Hallo", AbrechnungErstellenService.textAusBase64(ok.protokolldatei()));
        assertNotNull(ok.abrechnungsdatei());

        AbrechnungErstellenService.Ergebnis fehler =
                AbrechnungErstellenService.Ergebnis.fehler("Kaputt");
        assertEquals(AbrechnungErstellenStatus.Error, fehler.status());
        assertEquals("Kaputt", AbrechnungErstellenService.textAusBase64(fehler.protokolldatei()));
        assertNull(fehler.abrechnungsdatei());
    }
}
