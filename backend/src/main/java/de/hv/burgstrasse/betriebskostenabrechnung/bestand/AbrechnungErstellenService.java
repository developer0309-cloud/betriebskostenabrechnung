package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.function.Consumer;

/**
 * Stub: erstellt noch keine echte Abrechnung, liefert aber Protokoll und Platzhalter-PDF.
 */
@ApplicationScoped
public class AbrechnungErstellenService {

    /**
     * Minimales, syntaktisch gültiges PDF (eine leere Seite) als Stub-Abrechnungsdatei.
     */
    static final byte[] STUB_PDF = (
            "%PDF-1.1\n"
                    + "1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n"
                    + "2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj\n"
                    + "3 0 obj<</Type/Page/MediaBox[0 0 612 792]/Parent 2 0 R>>endobj\n"
                    + "xref\n"
                    + "0 4\n"
                    + "0000000000 65535 f \n"
                    + "0000000009 00000 n \n"
                    + "0000000052 00000 n \n"
                    + "0000000101 00000 n \n"
                    + "trailer<</Size 4/Root 1 0 R>>\n"
                    + "startxref\n"
                    + "178\n"
                    + "%%EOF\n")
            .getBytes(StandardCharsets.US_ASCII);

    @Inject
    AllgemeinstromBerechnung allgemeinstromBerechnung;

    public Ergebnis erstellen(int jahr) {
        return erstellen(jahr, protokoll -> allgemeinstromBerechnung.berechnen(jahr, protokoll));
    }

    /** Package-sichtbar für Tests des Fehlerpfads. */
    Ergebnis erstellen(int jahr, Consumer<Protokoll> kostenartenSchritt) {
        Protokoll protokoll = new Protokoll();
        protokoll.zeile("Abrechnung erstellen für Kalenderjahr %d", jahr);
        try {
            kostenartenSchritt.accept(protokoll);
            protokoll.zeile("Allgemeinstrom-Berechnung abgeschlossen.");
            protokoll.zeile("Stub: Abrechnung erfolgreich erstellt.");
            return Ergebnis.ok(protokoll.text());
        } catch (RuntimeException ex) {
            String grund = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            protokoll.zeile("Fehler: %s", grund);
            return Ergebnis.fehler(protokoll.text());
        }
    }

    /**
     * Ergebnis der Abrechnungserstellung. Dateiinhalte sind Base64 (UTF-8-Text bzw. PDF-Bytes).
     */
    public record Ergebnis(
            AbrechnungErstellenStatus status, String protokolldatei, String abrechnungsdatei) {
        static Ergebnis ok(String protokollText) {
            return new Ergebnis(
                    AbrechnungErstellenStatus.OK,
                    textAlsBase64(protokollText),
                    Base64.getEncoder().encodeToString(STUB_PDF));
        }

        static Ergebnis fehler(String protokollText) {
            return new Ergebnis(
                    AbrechnungErstellenStatus.Error, textAlsBase64(protokollText), null);
        }
    }

    static String textAlsBase64(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    static String textAusBase64(String base64) {
        return new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
    }
}
