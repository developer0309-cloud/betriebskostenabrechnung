package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Erstellt die Betriebskostenabrechnung: Protokoll, Abrechnungsdaten und PDF
 * (Titelseite, Gesamtergebnis, Kostenverteilung, Prüfungen, Anschreiben und
 * Einzelabrechnungen je Mietvertrag, Mieter-Erläuterung).
 */
@ApplicationScoped
public class AbrechnungErstellenService {

    private static final ZoneId ZONE_BERLIN = ZoneId.of("Europe/Berlin");

    @ConfigProperty(name = "quarkus.application.version", defaultValue = "0.7.0")
    String appVersion;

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

    @Inject
    DirekteKostenBerechnung direkteKostenBerechnung;

    public Ergebnis erstellen(int jahr) {
        return erstellen(jahr, (protokoll, aktive, daten) -> {
            allgemeinstromBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Allgemeinstrom-Berechnung abgeschlossen.");
            niederschlagswasserBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Niederschlagswasser-Berechnung abgeschlossen.");
            muellabfuhrBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Müllabfuhr-Berechnung abgeschlossen.");
            strassenreinigungBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Strassenreinigung-Berechnung abgeschlossen.");
            grundsteuerBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Grundsteuer-Berechnung abgeschlossen.");
            versicherungenBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Versicherungen-Berechnung abgeschlossen.");
            gebaeudereinigungBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Gebäudereinigung-Berechnung abgeschlossen.");
            wartungRauchwarnmelderHhBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Wartung Rauchwarnmelder HH-Berechnung abgeschlossen.");
            wartungRauchwarnmelderVhBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Wartung Rauchwarnmelder VH-Berechnung abgeschlossen.");
            wasserkostenHhBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Wasserkosten HH-Berechnung abgeschlossen.");
            abwasserkostenHhBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Abwasserkosten HH-Berechnung abgeschlossen.");
            wasserkostenVhBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Wasserkosten VH-Berechnung abgeschlossen.");
            abwasserkostenVhBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Abwasserkosten VH-Berechnung abgeschlossen.");
            direkteKostenBerechnung.berechnen(jahr, protokoll, aktive, daten);
            protokoll.zeile("Direkte-Kosten-Berechnung abgeschlossen.");
        });
    }

    /** Package-sichtbar für Tests des Fehlerpfads. */
    Ergebnis erstellen(int jahr, KostenartenSchritt kostenartenSchritt) {
        Protokoll protokoll = new Protokoll();
        Abrechnungsdaten daten = new Abrechnungsdaten(jahr);
        protokoll.zeile("Abrechnung erstellen für Kalenderjahr %d", jahr);
        try {
            List<Mietvertrag> aktive = aktiveMietvertraegeImJahr(jahr);
            protokoll.zeile(
                    "Kalenderjahr %d — %d aktive Mietverträge im Abrechnungsjahrzeitraum",
                    jahr, aktive.size());
            kostenartenSchritt.ausfuehren(protokoll, aktive, daten);
            daten.erfasseVorauszahlungen(aktive);
            byte[] pdf = AbrechnungPdf.erzeugen(
                    daten,
                    liegenschaftAdresse(),
                    appVersion,
                    LocalDate.now(ZONE_BERLIN));
            protokoll.zeile("Abrechnung erfolgreich erstellt.");
            return Ergebnis.ok(protokoll.text(), daten, pdf);
        } catch (RuntimeException ex) {
            String grund = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            protokoll.zeile("Fehler: %s", grund);
            return Ergebnis.fehler(protokoll.text(), daten);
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

    static String liegenschaftAdresse() {
        Liegenschaft liegenschaft = Liegenschaft.findById(1L);
        if (liegenschaft == null || liegenschaft.bezeichnung == null || liegenschaft.bezeichnung.isBlank()) {
            return Liegenschaft.<Liegenschaft>listAll().stream()
                    .map(zeile -> zeile.bezeichnung)
                    .filter(name -> name != null && !name.isBlank())
                    .findFirst()
                    .orElse("");
        }
        return liegenschaft.bezeichnung;
    }

    /**
     * Ergebnis der Abrechnungserstellung. Dateiinhalte sind Base64 (UTF-8-Text bzw. PDF-Bytes).
     * {@code abrechnungsdaten} sind transient gesammelte Anteile (auch teilweise bei Error).
     */
    public record Ergebnis(
            AbrechnungErstellenStatus status,
            String protokolldatei,
            String abrechnungsdatei,
            Abrechnungsdaten abrechnungsdaten) {
        static Ergebnis ok(String protokollText, Abrechnungsdaten daten, byte[] pdf) {
            return new Ergebnis(
                    AbrechnungErstellenStatus.OK,
                    textAlsBase64(protokollText),
                    Base64.getEncoder().encodeToString(pdf),
                    daten);
        }

        /** Test-Hilfsfabrik ohne explizite Abrechnungsdaten. */
        static Ergebnis ok(String protokollText) {
            Abrechnungsdaten daten = new Abrechnungsdaten(0);
            return ok(protokollText, daten, AbrechnungPdf.erzeugen(daten, "Burgstraße 37"));
        }

        static Ergebnis fehler(String protokollText, Abrechnungsdaten daten) {
            return new Ergebnis(
                    AbrechnungErstellenStatus.Error, textAlsBase64(protokollText), null, daten);
        }

        static Ergebnis fehler(String protokollText) {
            return fehler(protokollText, new Abrechnungsdaten(0));
        }
    }

    @FunctionalInterface
    interface KostenartenSchritt {
        void ausfuehren(Protokoll protokoll, List<Mietvertrag> aktive, Abrechnungsdaten daten);
    }

    static String textAlsBase64(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    static String textAusBase64(String base64) {
        return new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
    }
}
