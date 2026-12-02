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
    void berechnenSchreibtGrunddatenInsProtokollAuchOhneRelevanteVertraege() {
        Protokoll protokoll = new Protokoll();
        IllegalStateException fehler = assertThrows(
                IllegalStateException.class,
                () -> berechnung.berechnen(2025, protokoll, List.of()));
        assertTrue(fehler.getMessage().contains("Keine relevanten Mietverträge"));
        String text = protokoll.text();
        assertTrue(text.contains("Kalenderjahr 2025 — Berechnung Allgemeinstrom"));
        assertTrue(text.contains("Zeitraum:"));
        assertTrue(text.contains("Jahresdauer: 365 Tage"));
        assertTrue(text.contains("Allgemeinstrom Belegbetrag:"));
        assertTrue(text.contains("Keine relevanten Mietverträge für Allgemeinstrom"));
    }

    @Test
    void erstellenOhneRelevanteVertraegeLiefertErrorMitProtokoll() {
        AbrechnungErstellenService.Ergebnis ergebnis = erstellenService.erstellen(2026);
        assertEquals(AbrechnungErstellenStatus.Error, ergebnis.status());
        String protokoll = AbrechnungErstellenService.textAusBase64(ergebnis.protokolldatei());
        assertTrue(protokoll.contains("aktive Mietverträge im Abrechnungsjahrzeitraum"));
        assertTrue(protokoll.contains("Kalenderjahr 2026 — Berechnung Allgemeinstrom"));
        assertTrue(protokoll.contains("Jahresdauer: 365 Tage"));
        assertTrue(protokoll.contains("Keine relevanten Mietverträge"));
        assertTrue(protokoll.contains("Fehler:"));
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

    @Test
    @TestTransaction
    void relevanteMietvertraegeSindWieUebersichtSortiert() {
        // Lexikografisch nach ID: VH-1.OG vor VH-EG; Übersicht: Gebäude, Mieteinheit-ID → EG vor 1.OG, VH vor HH.
        NatuerlichePerson personA = person("Sort", "Eins");
        NatuerlichePerson personB = person("Sort", "Zwei");
        NatuerlichePerson personC = person("Sort", "Drei");
        Mieter mieterA = mieter(personA);
        Mieter mieterB = mieter(personB);
        Mieter mieterC = mieter(personC);
        Mietvertrag vertragOg = vertrag(
                "VH-1.OG-9801", 2L, mieterB, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        Mietvertrag vertragHh = vertrag(
                "HH-1.OG-9802", 7L, mieterC, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        Mietvertrag vertragEg = vertrag(
                "VH-EG-9803", 1L, mieterA, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertragOg, Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertragHh, Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertragEg, Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "30.00");

        Protokoll protokoll = new Protokoll();
        berechnung.berechnen(2025, protokoll, aktiveImJahr(2025));
        String text = protokoll.text();

        int posEg = text.indexOf("MV VH-EG-9803");
        int posOg = text.indexOf("MV VH-1.OG-9801");
        int posHh = text.indexOf("MV HH-1.OG-9802");
        assertTrue(posEg >= 0 && posOg >= 0 && posHh >= 0);
        assertTrue(posEg < posOg, "VH-EG vor VH-1.OG wie in der Übersicht");
        assertTrue(posOg < posHh, "VH vor HH wie in der Übersicht");
    }

    @Test
    @TestTransaction
    void umlageNachWohnflaecheBerechnetVorlaeufigeAnteile() {
        NatuerlichePerson personA = person("Anna", "Alpha");
        NatuerlichePerson personB = person("Bert", "Beta");
        Mieter mieterA = mieter(personA);
        Mieter mieterB = mieter(personB);
        // VH-EG = 45.75, VH-1.OG = 84.15
        Mietvertrag vertragA = vertrag(
                "VH-EG-9701", 1L, mieterA, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        Mietvertrag vertragB = vertrag(
                "VH-1.OG-9702", 2L, mieterB, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertragA, Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertragB, Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "129.90");

        Protokoll protokoll = new Protokoll();
        berechnung.berechnen(2025, protokoll, aktiveImJahr(2025));
        String text = protokoll.text();

        BigDecimal flaecheA = new BigDecimal("45.75");
        BigDecimal flaecheB = new BigDecimal("84.15");
        // Volljahr: zeitgewichtet entspricht der Flächensumme
        BigDecimal gesamt = zeitgewichtet(flaecheA, 365, 365).add(zeitgewichtet(flaecheB, 365, 365));
        BigDecimal betrag = new BigDecimal("129.90");
        BigDecimal anteilA = erwartet(betrag, flaecheA, 365, gesamt, 365);
        BigDecimal anteilB = erwartet(betrag, flaecheB, 365, gesamt, 365);
        BigDecimal summe = anteilA.add(anteilB);

        assertTrue(text.contains("2 relevante Mietverträge"));
        assertTrue(text.contains("MV VH-EG-9701 — Mieter: Anna Alpha"));
        assertTrue(text.contains("Umlagenschlüssel: Wohnfläche"));
        assertTrue(text.contains("individuelle Bezugsgröße: 45.75"));
        assertTrue(text.contains("Abrechnungsdauer: 365"));
        assertTrue(text.contains("Gesamtbezugsgröße: " + gesamt.toPlainString()));
        assertTrue(text.contains("Abrechnungsjahrdauer: 365"));
        assertTrue(text.contains("Belegbetrag: 129.90"));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilA.toPlainString()));
        assertTrue(text.contains("MV VH-1.OG-9702 — Mieter: Bert Beta"));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilB.toPlainString()));
        assertTrue(text.contains(
                "vorläufige Gesamtsumme Allgemeinstrom: " + summe.toPlainString() + " EUR"));
    }

    @Test
    @TestTransaction
    void umlageNachWohnflaecheUndTeiljahr() {
        NatuerlichePerson personA = person("Anna", "Teil");
        NatuerlichePerson personB = person("Bert", "Voll");
        Mieter mieterA = mieter(personA);
        Mieter mieterB = mieter(personB);
        // VH-EG = 45.75 (Halbjahr), VH-1.OG = 84.15 (Volljahr)
        Mietvertrag vertragA = vertrag(
                "VH-EG-9705", 1L, mieterA, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30));
        Mietvertrag vertragB = vertrag(
                "VH-1.OG-9706", 2L, mieterB, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertragA, Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertragB, Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "129.90");

        Protokoll protokoll = new Protokoll();
        berechnung.berechnen(2025, protokoll, aktiveImJahr(2025));
        String text = protokoll.text();

        int dauerA = Abrechnungsdauer.aus(vertragA, Abrechnungsjahrzeitraum.aus(2025)).tage();
        assertEquals(181, dauerA);
        // Gesamt = 45.75*(181/365) + 84.15*(365/365), nicht Summe der Wohnflächen
        BigDecimal flaecheA = new BigDecimal("45.75");
        BigDecimal flaecheB = new BigDecimal("84.15");
        BigDecimal gesamt = zeitgewichtet(flaecheA, dauerA, 365).add(zeitgewichtet(flaecheB, 365, 365));
        BigDecimal anteilA = erwartet(new BigDecimal("129.90"), flaecheA, dauerA, gesamt, 365);
        BigDecimal anteilB = erwartet(new BigDecimal("129.90"), flaecheB, 365, gesamt, 365);

        assertTrue(text.contains("Umlagenschlüssel: Wohnfläche"));
        assertTrue(text.contains("individuelle Bezugsgröße: 45.75"));
        assertTrue(text.contains("Abrechnungsdauer: 181"));
        assertTrue(text.contains("Gesamtbezugsgröße: " + gesamt.toPlainString()));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilA.toPlainString()));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilB.toPlainString()));
        assertTrue(text.contains(
                "vorläufige Gesamtsumme Allgemeinstrom: "
                        + anteilA.add(anteilB).toPlainString()
                        + " EUR"));
    }

    @Test
    @TestTransaction
    void umlageNachPersonenUndTeiljahr() {
        NatuerlichePerson p1 = person("Clara", "Eins");
        NatuerlichePerson p2 = person("Dieter", "Zwei");
        NatuerlichePerson p3 = person("Eva", "Drei");
        Mieter mieterA = mieter(p1, p2); // 2 Personen
        Mieter mieterB = mieter(p3); // 1 Person
        Mietvertrag vertragA = vertrag(
                "VH-EG-9711", 1L, mieterA, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30));
        Mietvertrag vertragB = vertrag(
                "VH-1.OG-9712", 2L, mieterB, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertragA, Kostenschluessel.PERSONEN);
        zuordnung(vertragB, Kostenschluessel.PERSONEN);
        beleg(2025, "100.00");

        Protokoll protokoll = new Protokoll();
        berechnung.berechnen(2025, protokoll, aktiveImJahr(2025));
        String text = protokoll.text();

        int dauerA = Abrechnungsdauer.aus(vertragA, Abrechnungsjahrzeitraum.aus(2025)).tage();
        assertEquals(181, dauerA);
        // Gesamt = 2*(181/365) + 1*(365/365), nicht Summe der Personen (3)
        BigDecimal gesamt = zeitgewichtet(new BigDecimal("2"), dauerA, 365)
                .add(zeitgewichtet(new BigDecimal("1"), 365, 365));
        BigDecimal anteilA = erwartet(new BigDecimal("100.00"), new BigDecimal("2"), dauerA, gesamt, 365);
        BigDecimal anteilB = erwartet(new BigDecimal("100.00"), new BigDecimal("1"), 365, gesamt, 365);

        assertTrue(text.contains("Umlagenschlüssel: Personen"));
        assertTrue(text.contains("individuelle Bezugsgröße: 2"));
        assertTrue(text.contains("Abrechnungsdauer: 181"));
        assertTrue(text.contains("Gesamtbezugsgröße: " + gesamt.toPlainString()));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilA.toPlainString()));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilB.toPlainString()));
        assertTrue(text.contains(
                "vorläufige Gesamtsumme Allgemeinstrom: "
                        + anteilA.add(anteilB).toPlainString()
                        + " EUR"));
    }

    @Test
    @TestTransaction
    void gemischteSchluesselNutzenGetrennteGesamtgroessen() {
        NatuerlichePerson p1 = person("Felix", "Flaeche");
        NatuerlichePerson p2 = person("Greta", "Person");
        Mieter mieterA = mieter(p1);
        Mieter mieterB = mieter(p2);
        Mietvertrag vertragA = vertrag(
                "VH-EG-9721", 1L, mieterA, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        Mietvertrag vertragB = vertrag(
                "VH-1.OG-9722", 2L, mieterB, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertragA, Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertragB, Kostenschluessel.PERSONEN);
        beleg(2025, "50.00");

        Protokoll protokoll = new Protokoll();
        berechnung.berechnen(2025, protokoll, aktiveImJahr(2025));
        String text = protokoll.text();

        BigDecimal wohnflaecheGesamt = zeitgewichtet(new BigDecimal("45.75"), 365, 365);
        BigDecimal personenGesamt = zeitgewichtet(new BigDecimal("1"), 365, 365);

        assertTrue(text.contains("MV VH-EG-9721"));
        assertTrue(text.contains("Gesamtbezugsgröße: " + wohnflaecheGesamt.toPlainString()));
        assertTrue(text.contains("MV VH-1.OG-9722"));
        assertTrue(text.contains("Gesamtbezugsgröße: " + personenGesamt.toPlainString()));
    }

    @Test
    @TestTransaction
    void vertragOhneAllgemeinstromUmlageIstNichtRelevant() {
        NatuerlichePerson person = person("Ohne", "Umlage");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9731", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        // andere Kostenart — zählt nicht
        MietvertragKostenartZuordnung zeile = new MietvertragKostenartZuordnung();
        zeile.mietvertrag = vertrag;
        zeile.kostenart = Kostenart.findById("BetriebsstromHzVH");
        zeile.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        zeile.persist();
        beleg(2025, "10.00");

        // aktiv im Jahr, aber ohne Allgemeinstrom-Umlage → Filter erst in der Subroutine
        List<Mietvertrag> aktive = List.of(vertrag);
        Protokoll protokoll = new Protokoll();
        IllegalStateException fehler = assertThrows(
                IllegalStateException.class,
                () -> berechnung.berechnen(2025, protokoll, aktive));
        assertTrue(fehler.getMessage().contains("Keine relevanten Mietverträge"));
    }

    @Test
    @TestTransaction
    void aktiverVertragAusserhalbUebergabeWirdNichtBeruecksichtigt() {
        NatuerlichePerson person = person("Nur", "Uebergabe");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9735", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "10.00");

        // Jahr-Schnitt liegt bei der Einstiegsfunktion; leere Übergabe → kein relevanter MV
        Protokoll protokoll = new Protokoll();
        IllegalStateException fehler = assertThrows(
                IllegalStateException.class,
                () -> berechnung.berechnen(2025, protokoll, List.of()));
        assertTrue(fehler.getMessage().contains("Keine relevanten Mietverträge"));
    }

    @Test
    @TestTransaction
    void erstellenMitRelevantemVertragLiefertOk() {
        NatuerlichePerson person = person("Ok", "Fall");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9741", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "20.00");

        AbrechnungErstellenService.Ergebnis ergebnis = erstellenService.erstellen(2025);
        assertEquals(AbrechnungErstellenStatus.OK, ergebnis.status());
        String protokoll = AbrechnungErstellenService.textAusBase64(ergebnis.protokolldatei());
        assertTrue(protokoll.contains("vorläufiger Kostenanteil:"));
        assertTrue(protokoll.contains("vorläufige Gesamtsumme Allgemeinstrom:"));
        assertTrue(protokoll.contains("Allgemeinstrom-Berechnung abgeschlossen."));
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
                        AllgemeinstromBerechnung.ANTEIL_SKALA,
                        RoundingMode.HALF_UP);
    }

    /** Individuelle Bezugsgröße × Abrechnungsdauer / Abrechnungsjahrdauer (Gesamtbezugsgröße). */
    private static BigDecimal zeitgewichtet(
            BigDecimal individuelle, int abrechnungsdauer, int jahresdauer) {
        return individuelle
                .multiply(BigDecimal.valueOf(abrechnungsdauer))
                .divide(
                        BigDecimal.valueOf(jahresdauer),
                        AllgemeinstromBerechnung.ANTEIL_SKALA,
                        RoundingMode.HALF_UP);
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

    private static MietvertragKostenartZuordnung zuordnung(
            Mietvertrag vertrag, Kostenschluessel schluessel) {
        MietvertragKostenartZuordnung zeile = new MietvertragKostenartZuordnung();
        zeile.mietvertrag = vertrag;
        zeile.kostenart = Kostenart.findById(AllgemeinstromBerechnung.KOSTENART_NAME);
        zeile.kostenschluessel = schluessel;
        zeile.persist();
        return zeile;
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
