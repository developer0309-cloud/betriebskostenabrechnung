package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

@QuarkusTest
class WasserkostenHhBerechnungTest {
    @Inject
    WasserkostenHhBerechnung berechnung;

    @Inject
    AbrechnungErstellenService erstellenService;

    @Test
    void katalognameIstWasserkostenHh() {
        assertEquals("Wasserkosten HH", WasserkostenHhBerechnung.KOSTENART_NAME);
    }

    @Test
    void berechnenSchreibtGrunddatenInsProtokollAuchOhneRelevanteVertraege() {
        Protokoll protokoll = new Protokoll();
        IllegalStateException fehler = assertThrows(
                IllegalStateException.class,
                () -> berechnung.berechnen(2025, protokoll, List.of()));
        assertTrue(fehler.getMessage().contains("Keine relevanten Mietverträge"));
        String text = protokoll.text();
        assertTrue(text.contains("Kalenderjahr 2025 — Berechnung Wasserkosten HH"));
        assertTrue(text.contains("Zeitraum:"));
        assertTrue(text.contains("Jahresdauer: 365 Tage"));
        assertTrue(text.contains("Wasserkosten HH Belegbetrag:"));
        assertTrue(text.contains("Keine relevanten Mietverträge für Wasserkosten HH"));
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
        assertTrue(protokoll.text().contains("kein Beleg für Kostenart Wasserkosten HH"));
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

    @Test
    @TestTransaction
    void umlageNachWohnflaecheNutztKonstanteWFlHH() {
        NatuerlichePerson personA = person("Anna", "Wasser");
        NatuerlichePerson personB = person("Bert", "Wasser");
        Mieter mieterA = mieter(personA);
        Mieter mieterB = mieter(personB);
        Mietvertrag vertragA = vertrag(
                "HH-1.OG-8821", 7L, mieterA, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        Mietvertrag vertragB = vertrag(
                "HH-2.OG-8822", 8L, mieterB, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertragA);
        zuordnung(vertragB);
        beleg(2025, "129.90");

        Protokoll protokoll = new Protokoll();
        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        berechnung.berechnen(2025, protokoll, aktiveImJahr(2025), daten);
        String text = protokoll.text();

        BigDecimal flaecheA = new BigDecimal("44.39");
        BigDecimal flaecheB = new BigDecimal("44.39");
        BigDecimal gesamt = wohnflaecheHhKonstante();
        assertEquals(0, gesamt.compareTo(new BigDecimal("128.73")));
        BigDecimal betrag = new BigDecimal("129.90");
        BigDecimal anteilA = erwartet(betrag, flaecheA, 365, gesamt, 365);
        BigDecimal anteilB = erwartet(betrag, flaecheB, 365, gesamt, 365);
        BigDecimal summe = anteilA.add(anteilB);

        assertTrue(text.contains("2 relevante Mietverträge"));
        assertTrue(text.contains("Umlagenschlüssel: Wohnfläche"));
        assertTrue(text.contains("Gesamtbezugsgröße: " + gesamt.toPlainString()));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilA.toPlainString()));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilB.toPlainString()));
        assertTrue(text.contains(
                "vorläufige Gesamtsumme Wasserkosten HH: " + summe.toPlainString() + " EUR"));

        BigDecimal faktor = BigDecimal.ONE.setScale(WasserkostenHhBerechnung.ANTEIL_SKALA);
        BigDecimal finalA = anteilA.multiply(faktor).setScale(WasserkostenHhBerechnung.FINAL_ANTEIL_SKALA, RoundingMode.DOWN);
        BigDecimal finalB = anteilB.multiply(faktor).setScale(WasserkostenHhBerechnung.FINAL_ANTEIL_SKALA, RoundingMode.DOWN);
        BigDecimal finaleSumme = finalA.add(finalB);
        assertTrue(text.contains("Korrekturfaktor Wasserkosten HH: " + faktor.toPlainString()));
        assertTrue(text.contains(
                "finale Gesamtsumme Wasserkosten HH: "
                        + finaleSumme.toPlainString()
                        + " EUR"));
        assertTrue(text.contains("über Direkte Kosten"));
        assertEquals(
                0,
                daten.getUmlagenNachKostenart()
                        .get(WasserkostenHhBerechnung.KOSTENART_NAME)
                        .compareTo(finaleSumme));
        assertEquals(
                0,
                daten.getUmgelegtNachKostenart()
                        .get(WasserkostenHhBerechnung.KOSTENART_NAME)
                        .compareTo(finaleSumme));
    }

    @Test
    @TestTransaction
    void umlageNachWohnflaecheUndTeiljahr() {
        NatuerlichePerson personA = person("Anna", "Teil");
        NatuerlichePerson personB = person("Bert", "Voll");
        Mieter mieterA = mieter(personA);
        Mieter mieterB = mieter(personB);
        Mietvertrag vertragA = vertrag(
                "HH-1.OG-8825", 7L, mieterA, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30));
        Mietvertrag vertragB = vertrag(
                "HH-2.OG-8826", 8L, mieterB, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertragA);
        zuordnung(vertragB);
        beleg(2025, "129.90");

        Protokoll protokoll = new Protokoll();
        berechnung.berechnen(2025, protokoll, aktiveImJahr(2025));
        String text = protokoll.text();

        int dauerA = Abrechnungsdauer.aus(vertragA, Abrechnungsjahrzeitraum.aus(2025)).tage();
        assertEquals(181, dauerA);
        BigDecimal flaecheA = new BigDecimal("44.39");
        BigDecimal flaecheB = new BigDecimal("44.39");
        BigDecimal gesamt = wohnflaecheHhKonstante();
        BigDecimal anteilA = erwartet(new BigDecimal("129.90"), flaecheA, dauerA, gesamt, 365);
        BigDecimal anteilB = erwartet(new BigDecimal("129.90"), flaecheB, 365, gesamt, 365);

        assertTrue(text.contains("Abrechnungsdauer: 181"));
        assertTrue(text.contains("Gesamtbezugsgröße: " + gesamt.toPlainString()));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilA.toPlainString()));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilB.toPlainString()));
    }

    @Test
    @TestTransaction
    void unzulaessigerSchluesselScheitert() {
        NatuerlichePerson person = person("Falsch", "Schluessel");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "HH-1.OG-8830", 7L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        MietvertragKostenartZuordnung zeile = new MietvertragKostenartZuordnung();
        zeile.mietvertrag = vertrag;
        zeile.kostenart = Kostenart.findById(WasserkostenHhBerechnung.KOSTENART_NAME);
        zeile.kostenschluessel = Kostenschluessel.MIETFLAECHE;
        zeile.persist();
        beleg(2025, "10.00");

        Protokoll protokoll = new Protokoll();
        IllegalStateException fehler = assertThrows(
                IllegalStateException.class,
                () -> berechnung.berechnen(2025, protokoll, aktiveImJahr(2025)));
        assertTrue(fehler.getMessage().contains("Unzulässiger Umlagenschlüssel"));
    }

    @Test
    @TestTransaction
    void erstellenBindetWasserkostenHhEin() {
        NatuerlichePerson person = person("Erstellen", "Wasser");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "HH-1.OG-8897", 7L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnungAlleKostenarten(vertrag);

        AbrechnungErstellenService.Ergebnis ergebnis = erstellenService.erstellen(2025);
        assertEquals(AbrechnungErstellenStatus.OK, ergebnis.status());
        String protokoll = AbrechnungErstellenService.textAusBase64(ergebnis.protokolldatei());
        assertTrue(protokoll.contains("vorläufige Gesamtsumme Wasserkosten HH:"));
        assertTrue(protokoll.contains("Korrekturfaktor Wasserkosten HH:"));
        assertTrue(protokoll.contains("finale Gesamtsumme Wasserkosten HH:"));
        assertTrue(protokoll.contains("Wasserkosten HH-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Wasserkosten VH-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Abwasserkosten HH-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Abwasserkosten VH-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Wartung Rauchwarnmelder VH-Berechnung abgeschlossen."));
    }

    private static void zuordnungAlleKostenarten(Mietvertrag vertrag) {
        zuordnungMit(vertrag, AllgemeinstromBerechnung.KOSTENART_NAME, Kostenschluessel.WOHNFLAECHE, "1.00");
        zuordnungMit(
                vertrag, NiederschlagswasserBerechnung.KOSTENART_NAME, Kostenschluessel.MIETFLAECHE, "2.00");
        zuordnungMit(vertrag, MuellabfuhrBerechnung.KOSTENART_NAME, Kostenschluessel.MIETFLAECHE, "3.00");
        zuordnungMit(
                vertrag, StrassenreinigungBerechnung.KOSTENART_NAME, Kostenschluessel.MIETFLAECHE, "4.00");
        zuordnungMit(vertrag, GrundsteuerBerechnung.KOSTENART_NAME, Kostenschluessel.MIETFLAECHE, "5.00");
        zuordnungMit(vertrag, VersicherungenBerechnung.KOSTENART_NAME, Kostenschluessel.MIETFLAECHE, "6.00");
        zuordnungMit(
                vertrag, GebaeudereinigungBerechnung.KOSTENART_NAME, Kostenschluessel.WOHNEINHEIT, "7.00");
        zuordnungMit(
                vertrag,
                WartungRauchwarnmelderHhBerechnung.KOSTENART_NAME,
                Kostenschluessel.ANZAHL_RAUCHWARNMELDER,
                "8.00");
        zuordnungMit(
                vertrag,
                WartungRauchwarnmelderVhBerechnung.KOSTENART_NAME,
                Kostenschluessel.ANZAHL_RAUCHWARNMELDER,
                "9.00");
        zuordnungMit(
                vertrag,
                WasserkostenHhBerechnung.KOSTENART_NAME,
                Kostenschluessel.WOHNFLAECHE,
                "10.00");
        zuordnungMit(
                vertrag,
                AbwasserkostenHhBerechnung.KOSTENART_NAME,
                Kostenschluessel.WOHNFLAECHE,
                "11.00");
        zuordnungMit(
                vertrag,
                WasserkostenVhBerechnung.KOSTENART_NAME,
                Kostenschluessel.WOHNFLAECHE,
                "12.00");
        zuordnungMit(
                vertrag,
                AbwasserkostenVhBerechnung.KOSTENART_NAME,
                Kostenschluessel.WOHNFLAECHE,
                "13.00");
    }

    private static void zuordnungMit(
            Mietvertrag vertrag, String kostenart, Kostenschluessel schluessel, String betrag) {
        MietvertragKostenartZuordnung zeile = new MietvertragKostenartZuordnung();
        zeile.mietvertrag = vertrag;
        zeile.kostenart = Kostenart.findById(kostenart);
        zeile.kostenschluessel = schluessel;
        zeile.persist();
        Beleg beleg = new Beleg();
        beleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        beleg.betrag = new BigDecimal(betrag);
        beleg.kostenart = Kostenart.findById(kostenart);
        beleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        beleg.persist();
    }

    private static List<Mietvertrag> aktiveImJahr(int jahr) {
        return AbrechnungErstellenService.aktiveMietvertraegeImJahr(jahr);
    }

    private static BigDecimal erwartet(
            BigDecimal betrag,
            BigDecimal individuelle,
            int abrechnungsdauer,
            BigDecimal gesamt,
            int jahresdauer) {
        return betrag
                .multiply(individuelle)
                .multiply(BigDecimal.valueOf(abrechnungsdauer))
                .divide(
                        gesamt.multiply(BigDecimal.valueOf(jahresdauer)),
                        WasserkostenHhBerechnung.ANTEIL_SKALA,
                        RoundingMode.HALF_UP);
    }

    private static BigDecimal wohnflaecheHhKonstante() {
        Konstante wflhh = Konstante.findById(WasserkostenHhBerechnung.KONSTANTE_WOHNFLAECHE_HH);
        return wflhh.wert;
    }

    private static NatuerlichePerson person(String vorname, String nachname) {
        NatuerlichePerson person = new NatuerlichePerson();
        person.vorname = vorname;
        person.nachname = nachname;
        person.persist();
        return person;
    }

    private static Mieter mieter(NatuerlichePerson... personen) {
        Mieter mieter = new Mieter();
        for (NatuerlichePerson person : personen) {
            mieter.personen.add(person);
        }
        mieter.persist();
        return mieter;
    }

    private static Mietvertrag vertrag(
            String id, long mieteinheitId, Mieter mieter, LocalDate beginn, LocalDate ende) {
        Mietvertrag vertrag = new Mietvertrag();
        vertrag.id = id;
        vertrag.mieteinheit = Mieteinheit.findById(mieteinheitId);
        vertrag.mieter = mieter;
        vertrag.vertragsbeginn = beginn;
        vertrag.vertragsende = ende;
        vertrag.erstelltAm = beginn;
        vertrag.persist();
        return vertrag;
    }

    private static MietvertragKostenartZuordnung zuordnung(Mietvertrag vertrag) {
        MietvertragKostenartZuordnung zeile = new MietvertragKostenartZuordnung();
        zeile.mietvertrag = vertrag;
        zeile.kostenart = Kostenart.findById(WasserkostenHhBerechnung.KOSTENART_NAME);
        zeile.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        zeile.persist();
        return zeile;
    }

    private static Beleg beleg(int jahr, String betrag) {
        Beleg beleg = new Beleg();
        beleg.abrechnungsjahr = Abrechnungsjahr.findById(jahr);
        beleg.betrag = new BigDecimal(betrag);
        beleg.kostenart = Kostenart.findById(WasserkostenHhBerechnung.KOSTENART_NAME);
        beleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        beleg.persist();
        return beleg;
    }
}
