package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.function.BiConsumer;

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

    @Inject
    NiederschlagswasserBerechnung niederschlagswasserBerechnung;

    @Inject
    MuellabfuhrBerechnung muellabfuhrBerechnung;

    @Inject
    StrassenreinigungBerechnung strassenreinigungBerechnung;

    @Inject
    GrundsteuerBerechnung grundsteuerBerechnung;

    @Inject
    VersicherungenBerechnung versicherungenBerechnung;

    @Inject
    GebaeudereinigungBerechnung gebaeudereinigungBerechnung;

    @Inject
    WartungRauchwarnmelderHhBerechnung wartungRauchwarnmelderHhBerechnung;

    @Inject
    WartungRauchwarnmelderVhBerechnung wartungRauchwarnmelderVhBerechnung;

    @Inject
    WasserkostenHhBerechnung wasserkostenHhBerechnung;

    @Inject
    AbwasserkostenHhBerechnung abwasserkostenHhBerechnung;

    @Inject
    WasserkostenVhBerechnung wasserkostenVhBerechnung;

    @Inject
    AbwasserkostenVhBerechnung abwasserkostenVhBerechnung;

    public Ergebnis erstellen(int jahr) {
        return erstellen(jahr, (protokoll, aktive) -> {
            allgemeinstromBerechnung.berechnen(jahr, protokoll, aktive);
            protokoll.zeile("Allgemeinstrom-Berechnung abgeschlossen.");
            niederschlagswasserBerechnung.berechnen(jahr, protokoll, aktive);
            protokoll.zeile("Niederschlagswasser-Berechnung abgeschlossen.");
            muellabfuhrBerechnung.berechnen(jahr, protokoll, aktive);
            protokoll.zeile("Müllabfuhr-Berechnung abgeschlossen.");
            strassenreinigungBerechnung.berechnen(jahr, protokoll, aktive);
            protokoll.zeile("Strassenreinigung-Berechnung abgeschlossen.");
            grundsteuerBerechnung.berechnen(jahr, protokoll, aktive);
            protokoll.zeile("Grundsteuer-Berechnung abgeschlossen.");
            versicherungenBerechnung.berechnen(jahr, protokoll, aktive);
            protokoll.zeile("Versicherungen-Berechnung abgeschlossen.");
            gebaeudereinigungBerechnung.berechnen(jahr, protokoll, aktive);
            protokoll.zeile("Gebäudereinigung-Berechnung abgeschlossen.");
            wartungRauchwarnmelderHhBerechnung.berechnen(jahr, protokoll, aktive);
            protokoll.zeile("Wartung Rauchwarnmelder HH-Berechnung abgeschlossen.");
            wartungRauchwarnmelderVhBerechnung.berechnen(jahr, protokoll, aktive);
            protokoll.zeile("Wartung Rauchwarnmelder VH-Berechnung abgeschlossen.");
            wasserkostenHhBerechnung.berechnen(jahr, protokoll, aktive);
            protokoll.zeile("Wasserkosten HH-Berechnung abgeschlossen.");
            abwasserkostenHhBerechnung.berechnen(jahr, protokoll, aktive);
            protokoll.zeile("Abwasserkosten HH-Berechnung abgeschlossen.");
            wasserkostenVhBerechnung.berechnen(jahr, protokoll, aktive);
            protokoll.zeile("Wasserkosten VH-Berechnung abgeschlossen.");
            abwasserkostenVhBerechnung.berechnen(jahr, protokoll, aktive);
            protokoll.zeile("Abwasserkosten VH-Berechnung abgeschlossen.");
        });
    }

    /** Package-sichtbar für Tests des Fehlerpfads. */
    Ergebnis erstellen(int jahr, BiConsumer<Protokoll, List<Mietvertrag>> kostenartenSchritt) {
        Protokoll protokoll = new Protokoll();
        protokoll.zeile("Abrechnung erstellen für Kalenderjahr %d", jahr);
        try {
            List<Mietvertrag> aktive = aktiveMietvertraegeImJahr(jahr);
            protokoll.zeile(
                    "Kalenderjahr %d — %d aktive Mietverträge im Abrechnungsjahrzeitraum",
                    jahr, aktive.size());
            kostenartenSchritt.accept(protokoll, aktive);
            protokoll.zeile("Stub: Abrechnung erfolgreich erstellt.");
            return Ergebnis.ok(protokoll.text());
        } catch (RuntimeException ex) {
            String grund = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            protokoll.zeile("Fehler: %s", grund);
            return Ergebnis.fehler(protokoll.text());
        }
    }

    /**
     * Aktive Mietverträge im Abrechnungsjahrzeitraum, sortiert wie die Mietvertrags-Übersicht.
     * Einstiegsmenge für die Kostenarten-Subroutinen.
     */
    static List<Mietvertrag> aktiveMietvertraegeImJahr(int jahr) {
        return Mietvertrag.<Mietvertrag>listAll().stream()
                .filter(vertrag -> Vertragsregeln.jahrSchneidetVertragszeit(
                        jahr, vertrag.vertragsbeginn, vertrag.vertragsende))
                .sorted(Mietvertrag.NACH_UEBERSICHT)
                .toList();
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
