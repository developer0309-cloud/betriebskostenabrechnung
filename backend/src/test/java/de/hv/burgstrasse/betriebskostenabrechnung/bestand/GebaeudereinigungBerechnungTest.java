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
class GebaeudereinigungBerechnungTest {
    @Inject
    GebaeudereinigungBerechnung berechnung;

    @Inject
    AbrechnungErstellenService erstellenService;

    @Test
    void katalognameIstGebäudereinigung() {
        assertEquals("Gebäudereinigung", GebaeudereinigungBerechnung.KOSTENART_NAME);
    }

    @Test
    void berechnenSchreibtGrunddatenInsProtokollAuchOhneRelevanteVertraege() {
        Protokoll protokoll = new Protokoll();
        IllegalStateException fehler = assertThrows(
                IllegalStateException.class,
                () -> berechnung.berechnen(2025, protokoll, List.of()));
        assertTrue(fehler.getMessage().contains("Keine relevanten Mietverträge"));
        String text = protokoll.text();
        assertTrue(text.contains("Kalenderjahr 2025 — Berechnung Gebäudereinigung"));
        assertTrue(text.contains("Zeitraum:"));
        assertTrue(text.contains("Jahresdauer: 365 Tage"));
        assertTrue(text.contains("Gebäudereinigung Belegbetrag:"));
        assertTrue(text.contains("Keine relevanten Mietverträge für Gebäudereinigung"));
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
        assertTrue(protokoll.text().contains("kein Beleg für Kostenart Gebäudereinigung"));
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
        NatuerlichePerson personA = person("Sort", "Eins");
        NatuerlichePerson personB = person("Sort", "Zwei");
        NatuerlichePerson personC = person("Sort", "Drei");
        Mieter mieterA = mieter(personA);
        Mieter mieterB = mieter(personB);
        Mieter mieterC = mieter(personC);
        Mietvertrag vertragOg = vertrag(
                "VH-1.OG-8401", 2L, mieterB, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        Mietvertrag vertragHh = vertrag(
                "HH-1.OG-8402", 7L, mieterC, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        Mietvertrag vertragEg = vertrag(
                "VH-EG-8403", 1L, mieterA, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertragOg);
        zuordnung(vertragHh);
        zuordnung(vertragEg);
        beleg(2025, "30.00");

        Protokoll protokoll = new Protokoll();
        berechnung.berechnen(2025, protokoll, aktiveImJahr(2025));
        String text = protokoll.text();

        int posEg = text.indexOf("MV VH-EG-8403");
        int posOg = text.indexOf("MV VH-1.OG-8401");
        int posHh = text.indexOf("MV HH-1.OG-8402");
        assertTrue(posEg >= 0 && posOg >= 0 && posHh >= 0);
        assertTrue(posEg < posOg, "VH-EG vor VH-1.OG wie in der Übersicht");
        assertTrue(posOg < posHh, "VH vor HH wie in der Übersicht");
    }

    @Test
    @TestTransaction
    void umlageNachWohneinheitBerechnetVorlaeufigeAnteile() {
        NatuerlichePerson personA = person("Anna", "Geb");
        NatuerlichePerson personB = person("Bert", "Wasser");
        Mieter mieterA = mieter(personA);
        Mieter mieterB = mieter(personB);
        Mietvertrag vertragA = vertrag(
                "VH-EG-8404", 1L, mieterA, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        Mietvertrag vertragB = vertrag(
                "VH-1.OG-8405", 2L, mieterB, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertragA);
        zuordnung(vertragB);
        beleg(2025, "129.90");

        Protokoll protokoll = new Protokoll();
        berechnung.berechnen(2025, protokoll, aktiveImJahr(2025));
        String text = protokoll.text();

        BigDecimal einheit = BigDecimal.ONE;
        // Gesamt = Summe zeitgewichteter 1er der betroffenen Verträge, nicht Mieteinheit.count()
        BigDecimal gesamt = zeitgewichtet(einheit, 365, 365).add(zeitgewichtet(einheit, 365, 365));
        BigDecimal betrag = new BigDecimal("129.90");
        BigDecimal anteilA = erwartet(betrag, einheit, 365, gesamt, 365);
        BigDecimal anteilB = erwartet(betrag, einheit, 365, gesamt, 365);
        BigDecimal summe = anteilA.add(anteilB);

        assertTrue(text.contains("2 relevante Mietverträge"));
        assertTrue(text.contains("MV VH-EG-8404 — Mieter: Anna Geb"));
        assertTrue(text.contains("Umlagenschlüssel: Wohneinheit"));
        assertTrue(text.contains("individuelle Bezugsgröße: 1"));
        assertTrue(text.contains("Abrechnungsdauer: 365"));
        assertTrue(text.contains("Gesamtbezugsgröße: " + gesamt.toPlainString()));
        assertTrue(text.contains("Abrechnungsjahrdauer: 365"));
        assertTrue(text.contains("Belegbetrag: 129.90"));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilA.toPlainString()));
        assertTrue(text.contains("MV VH-1.OG-8405 — Mieter: Bert Wasser"));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilB.toPlainString()));
        assertTrue(text.contains(
                "vorläufige Gesamtsumme Gebäudereinigung: " + summe.toPlainString() + " EUR"));

        BigDecimal faktor = betrag.divide(summe, GebaeudereinigungBerechnung.ANTEIL_SKALA, RoundingMode.HALF_UP);
        BigDecimal finalA = anteilA.multiply(faktor).setScale(
                GebaeudereinigungBerechnung.FINAL_ANTEIL_SKALA, RoundingMode.HALF_UP);
        BigDecimal finalB = anteilB.multiply(faktor).setScale(
                GebaeudereinigungBerechnung.FINAL_ANTEIL_SKALA, RoundingMode.HALF_UP);
        assertTrue(text.contains("Korrekturfaktor Gebäudereinigung: " + faktor.toPlainString()));
        assertTrue(text.contains(
                "MV VH-EG-8404 — vorläufiger Kostenanteil: "
                        + anteilA.toPlainString()
                        + ", Korrekturfaktor: "
                        + faktor.toPlainString()
                        + ", finaler Kostenanteil: "
                        + finalA.toPlainString()));
        assertTrue(text.contains(
                "MV VH-1.OG-8405 — vorläufiger Kostenanteil: "
                        + anteilB.toPlainString()
                        + ", Korrekturfaktor: "
                        + faktor.toPlainString()
                        + ", finaler Kostenanteil: "
                        + finalB.toPlainString()));
        assertTrue(text.contains(
                "finale Gesamtsumme Gebäudereinigung: "
                        + finalA.add(finalB).toPlainString()
                        + " EUR"));
    }

    @Test
    @TestTransaction
    void umlageNachWohneinheitUndTeiljahr() {
        NatuerlichePerson personA = person("Anna", "Teil");
        NatuerlichePerson personB = person("Bert", "Voll");
        Mieter mieterA = mieter(personA);
        Mieter mieterB = mieter(personB);
        Mietvertrag vertragA = vertrag(
                "VH-EG-8705", 1L, mieterA, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30));
        Mietvertrag vertragB = vertrag(
                "VH-1.OG-8706", 2L, mieterB, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertragA);
        zuordnung(vertragB);
        beleg(2025, "129.90");

        Protokoll protokoll = new Protokoll();
        berechnung.berechnen(2025, protokoll, aktiveImJahr(2025));
        String text = protokoll.text();

        int dauerA = Abrechnungsdauer.aus(vertragA, Abrechnungsjahrzeitraum.aus(2025)).tage();
        assertEquals(181, dauerA);
        // Gesamt = 1*(181/365) + 1*(365/365), nicht Mieteinheit.count()
        BigDecimal einheit = BigDecimal.ONE;
        BigDecimal gesamt = zeitgewichtet(einheit, dauerA, 365).add(zeitgewichtet(einheit, 365, 365));
        BigDecimal anteilA = erwartet(new BigDecimal("129.90"), einheit, dauerA, gesamt, 365);
        BigDecimal anteilB = erwartet(new BigDecimal("129.90"), einheit, 365, gesamt, 365);

        assertTrue(text.contains("Umlagenschlüssel: Wohneinheit"));
        assertTrue(text.contains("individuelle Bezugsgröße: 1"));
        assertTrue(text.contains("Abrechnungsdauer: 181"));
        assertTrue(text.contains("Gesamtbezugsgröße: " + gesamt.toPlainString()));
        BigDecimal summe = anteilA.add(anteilB);
        BigDecimal faktor = new BigDecimal("129.90")
                .divide(summe, GebaeudereinigungBerechnung.ANTEIL_SKALA, RoundingMode.HALF_UP);
        BigDecimal finalA = anteilA.multiply(faktor).setScale(
                GebaeudereinigungBerechnung.FINAL_ANTEIL_SKALA, RoundingMode.HALF_UP);
        BigDecimal finalB = anteilB.multiply(faktor).setScale(
                GebaeudereinigungBerechnung.FINAL_ANTEIL_SKALA, RoundingMode.HALF_UP);

        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilA.toPlainString()));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilB.toPlainString()));
        assertTrue(text.contains(
                "vorläufige Gesamtsumme Gebäudereinigung: " + summe.toPlainString() + " EUR"));
        assertTrue(text.contains("Korrekturfaktor Gebäudereinigung: " + faktor.toPlainString()));
        assertTrue(text.contains("finaler Kostenanteil: " + finalA.toPlainString()));
        assertTrue(text.contains("finaler Kostenanteil: " + finalB.toPlainString()));
        assertTrue(text.contains(
                "finale Gesamtsumme Gebäudereinigung: "
                        + finalA.add(finalB).toPlainString()
                        + " EUR"));
    }

    @Test
    @TestTransaction
    void belegbetragNullErgibtKorrekturfaktorEins() {
        NatuerlichePerson person = person("Null", "Betrag");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-8751", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag);
        // kein Beleg → Belegbetrag 0, vorläufige Summe 0 → Korrekturfaktor 1

        Protokoll protokoll = new Protokoll();
        berechnung.berechnen(2025, protokoll, aktiveImJahr(2025));
        String text = protokoll.text();

        assertTrue(text.contains("vorläufige Gesamtsumme Gebäudereinigung: 0"));
        assertTrue(text.contains("Korrekturfaktor Gebäudereinigung: 1.0000000000"));
        assertTrue(text.contains("finaler Kostenanteil: 0.00"));
        assertTrue(text.contains("finale Gesamtsumme Gebäudereinigung: 0.00 EUR"));
    }

    @Test
    void finalerAnteilRundetBuchhalterischHalfUpAufZweiStellen() {
        assertEquals(2, GebaeudereinigungBerechnung.FINAL_ANTEIL_SKALA);
        // 3. Nachkommastelle entscheidet: < 5 ab, >= 5 auf
        assertEquals(
                0,
                new BigDecimal("12.344")
                        .setScale(GebaeudereinigungBerechnung.FINAL_ANTEIL_SKALA, RoundingMode.HALF_UP)
                        .compareTo(new BigDecimal("12.34")));
        assertEquals(
                0,
                new BigDecimal("12.345")
                        .setScale(GebaeudereinigungBerechnung.FINAL_ANTEIL_SKALA, RoundingMode.HALF_UP)
                        .compareTo(new BigDecimal("12.35")));
    }

    @Test
    void korrekturfaktorIstQuotientAusBelegbetragUndVorlaeufigerSumme() {
        Protokoll protokoll = new Protokoll();
        BigDecimal faktor = GebaeudereinigungBerechnung.korrekturfaktor(
                new BigDecimal("100.00"), new BigDecimal("99.9999999999"), 2025, protokoll);
        assertEquals(
                0,
                new BigDecimal("100.00")
                        .divide(
                                new BigDecimal("99.9999999999"),
                                GebaeudereinigungBerechnung.ANTEIL_SKALA,
                                RoundingMode.HALF_UP)
                        .compareTo(faktor));
    }

    @Test
    void korrekturfaktorBeiNullDurchNullIstEins() {
        Protokoll protokoll = new Protokoll();
        assertEquals(
                0,
                BigDecimal.ONE
                        .setScale(GebaeudereinigungBerechnung.ANTEIL_SKALA)
                        .compareTo(GebaeudereinigungBerechnung.korrekturfaktor(
                                BigDecimal.ZERO, BigDecimal.ZERO, 2025, protokoll)));
    }

    @Test
    void korrekturfaktorBeiSummeNullUndPositivemBetragWirft() {
        Protokoll protokoll = new Protokoll();
        IllegalStateException fehler = assertThrows(
                IllegalStateException.class,
                () -> GebaeudereinigungBerechnung.korrekturfaktor(
                        new BigDecimal("10.00"), BigDecimal.ZERO, 2025, protokoll));
        assertTrue(fehler.getMessage().contains("vorläufige Gesamtsumme Gebäudereinigung 0"));
        assertTrue(protokoll.text().contains("Division durch null"));
    }

    @Test
    @TestTransaction
    void personenSchluesselIstUnzulaessig() {
        NatuerlichePerson person = person("Falsch", "Schluessel");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-8411", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        MietvertragKostenartZuordnung zeile = new MietvertragKostenartZuordnung();
        zeile.mietvertrag = vertrag;
        zeile.kostenart = Kostenart.findById(GebaeudereinigungBerechnung.KOSTENART_NAME);
        zeile.kostenschluessel = Kostenschluessel.PERSONEN;
        zeile.persist();
        beleg(2025, "10.00");

        Protokoll protokoll = new Protokoll();
        IllegalStateException fehler = assertThrows(
                IllegalStateException.class,
                () -> berechnung.berechnen(2025, protokoll, List.of(vertrag)));
        assertTrue(fehler.getMessage().contains("Unzulässiger Umlagenschlüssel"));
        assertTrue(fehler.getMessage().contains("Personen"));
    }

    @Test
    @TestTransaction
    void vertragOhneGebäudereinigungUmlageIstNichtRelevant() {
        NatuerlichePerson person = person("Ohne", "Umlage");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-8731", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        MietvertragKostenartZuordnung zeile = new MietvertragKostenartZuordnung();
        zeile.mietvertrag = vertrag;
        zeile.kostenart = Kostenart.findById(AllgemeinstromBerechnung.KOSTENART_NAME);
        zeile.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        zeile.persist();
        beleg(2025, "10.00");

        List<Mietvertrag> aktive = List.of(vertrag);
        Protokoll protokoll = new Protokoll();
        IllegalStateException fehler = assertThrows(
                IllegalStateException.class,
                () -> berechnung.berechnen(2025, protokoll, aktive));
        assertTrue(fehler.getMessage().contains("Keine relevanten Mietverträge"));
    }

    @Test
    @TestTransaction
    void umlageNachWohnflaecheBerechnetVorlaeufigeAnteile() {
        NatuerlichePerson personA = person("Anna", "Flaeche");
        NatuerlichePerson personB = person("Bert", "Flaeche");
        Mieter mieterA = mieter(personA);
        Mieter mieterB = mieter(personB);
        Mietvertrag vertragA = vertrag(
                "VH-EG-8412", 1L, mieterA, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        Mietvertrag vertragB = vertrag(
                "VH-1.OG-8413", 2L, mieterB, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnungWohnflaeche(vertragA);
        zuordnungWohnflaeche(vertragB);
        beleg(2025, "129.90");

        Protokoll protokoll = new Protokoll();
        berechnung.berechnen(2025, protokoll, aktiveImJahr(2025));
        String text = protokoll.text();

        BigDecimal flaecheA = new BigDecimal("45.75");
        BigDecimal flaecheB = new BigDecimal("84.15");
        // Gesamt = Konstante WFl, analog Niederschlagswasser
        BigDecimal gesamt = GebaeudereinigungBerechnung.wohnflaecheGesamtbezugsgröße();
        BigDecimal betrag = new BigDecimal("129.90");
        BigDecimal anteilA = erwartet(betrag, flaecheA, 365, gesamt, 365);
        BigDecimal anteilB = erwartet(betrag, flaecheB, 365, gesamt, 365);
        BigDecimal summe = anteilA.add(anteilB);
        BigDecimal faktor = betrag.divide(summe, GebaeudereinigungBerechnung.ANTEIL_SKALA, RoundingMode.HALF_UP);
        BigDecimal finalA = anteilA.multiply(faktor).setScale(
                GebaeudereinigungBerechnung.FINAL_ANTEIL_SKALA, RoundingMode.HALF_UP);
        BigDecimal finalB = anteilB.multiply(faktor).setScale(
                GebaeudereinigungBerechnung.FINAL_ANTEIL_SKALA, RoundingMode.HALF_UP);

        assertTrue(text.contains("Umlagenschlüssel: Wohnfläche"));
        assertTrue(text.contains("individuelle Bezugsgröße: 45.75"));
        assertTrue(text.contains("Gesamtbezugsgröße: " + gesamt.toPlainString()));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilA.toPlainString()));
        assertTrue(text.contains("vorläufiger Kostenanteil: " + anteilB.toPlainString()));
        assertTrue(text.contains(
                "vorläufige Gesamtsumme Gebäudereinigung: " + summe.toPlainString() + " EUR"));
        assertTrue(text.contains("Korrekturfaktor Gebäudereinigung: " + faktor.toPlainString()));
        assertTrue(text.contains("finaler Kostenanteil: " + finalA.toPlainString()));
        assertTrue(text.contains("finaler Kostenanteil: " + finalB.toPlainString()));
        assertTrue(text.contains(
                "finale Gesamtsumme Gebäudereinigung: "
                        + finalA.add(finalB).toPlainString()
                        + " EUR"));
    }

    @Test
    @TestTransaction
    void aktiverVertragAusserhalbUebergabeWirdNichtBeruecksichtigt() {
        NatuerlichePerson person = person("Nur", "Uebergabe");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-8435", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag);
        beleg(2025, "10.00");

        Protokoll protokoll = new Protokoll();
        IllegalStateException fehler = assertThrows(
                IllegalStateException.class,
                () -> berechnung.berechnen(2025, protokoll, List.of()));
        assertTrue(fehler.getMessage().contains("Keine relevanten Mietverträge"));
    }

    @Test
    @TestTransaction
    void erstellenMitRelevantemVertragLiefertOk() {
        NatuerlichePerson person = person("Ok", "Geb");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-8441", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag);
        beleg(2025, "20.00");
        // Einstieg ruft alle Kostenarten auf — alle brauchen Umlage + Beleg
        MietvertragKostenartZuordnung strom = new MietvertragKostenartZuordnung();
        strom.mietvertrag = vertrag;
        strom.kostenart = Kostenart.findById(AllgemeinstromBerechnung.KOSTENART_NAME);
        strom.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        strom.persist();
        Beleg stromBeleg = new Beleg();
        stromBeleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        stromBeleg.betrag = new BigDecimal("15.00");
        stromBeleg.kostenart = Kostenart.findById(AllgemeinstromBerechnung.KOSTENART_NAME);
        stromBeleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        stromBeleg.persist();
        MietvertragKostenartZuordnung niederschlag = new MietvertragKostenartZuordnung();
        niederschlag.mietvertrag = vertrag;
        niederschlag.kostenart = Kostenart.findById(NiederschlagswasserBerechnung.KOSTENART_NAME);
        niederschlag.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        niederschlag.persist();
        Beleg niederschlagBeleg = new Beleg();
        niederschlagBeleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        niederschlagBeleg.betrag = new BigDecimal("10.00");
        niederschlagBeleg.kostenart = Kostenart.findById(NiederschlagswasserBerechnung.KOSTENART_NAME);
        niederschlagBeleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        niederschlagBeleg.persist();
        MietvertragKostenartZuordnung muell = new MietvertragKostenartZuordnung();
        muell.mietvertrag = vertrag;
        muell.kostenart = Kostenart.findById(MuellabfuhrBerechnung.KOSTENART_NAME);
        muell.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        muell.persist();
        Beleg muellBeleg = new Beleg();
        muellBeleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        muellBeleg.betrag = new BigDecimal("12.00");
        muellBeleg.kostenart = Kostenart.findById(MuellabfuhrBerechnung.KOSTENART_NAME);
        muellBeleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        muellBeleg.persist();
        MietvertragKostenartZuordnung strasse = new MietvertragKostenartZuordnung();
        strasse.mietvertrag = vertrag;
        strasse.kostenart = Kostenart.findById(StrassenreinigungBerechnung.KOSTENART_NAME);
        strasse.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        strasse.persist();
        Beleg strasseBeleg = new Beleg();
        strasseBeleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        strasseBeleg.betrag = new BigDecimal("8.00");
        strasseBeleg.kostenart = Kostenart.findById(StrassenreinigungBerechnung.KOSTENART_NAME);
        strasseBeleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        strasseBeleg.persist();
        MietvertragKostenartZuordnung grundsteuer = new MietvertragKostenartZuordnung();
        grundsteuer.mietvertrag = vertrag;
        grundsteuer.kostenart = Kostenart.findById(GrundsteuerBerechnung.KOSTENART_NAME);
        grundsteuer.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        grundsteuer.persist();
        Beleg grundsteuerBeleg = new Beleg();
        grundsteuerBeleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        grundsteuerBeleg.betrag = new BigDecimal("9.00");
        grundsteuerBeleg.kostenart = Kostenart.findById(GrundsteuerBerechnung.KOSTENART_NAME);
        grundsteuerBeleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        grundsteuerBeleg.persist();
        MietvertragKostenartZuordnung versicherungen = new MietvertragKostenartZuordnung();
        versicherungen.mietvertrag = vertrag;
        versicherungen.kostenart = Kostenart.findById(VersicherungenBerechnung.KOSTENART_NAME);
        versicherungen.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        versicherungen.persist();
        Beleg versicherungenBeleg = new Beleg();
        versicherungenBeleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        versicherungenBeleg.betrag = new BigDecimal("7.00");
        versicherungenBeleg.kostenart = Kostenart.findById(VersicherungenBerechnung.KOSTENART_NAME);
        versicherungenBeleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        versicherungenBeleg.persist();
        MietvertragKostenartZuordnung rwmHh = new MietvertragKostenartZuordnung();
        rwmHh.mietvertrag = vertrag;
        rwmHh.kostenart = Kostenart.findById(WartungRauchwarnmelderHhBerechnung.KOSTENART_NAME);
        rwmHh.kostenschluessel = Kostenschluessel.ANZAHL_RAUCHWARNMELDER;
        rwmHh.persist();
        Beleg rwmHhBeleg = new Beleg();
        rwmHhBeleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        rwmHhBeleg.betrag = new BigDecimal("5.00");
        rwmHhBeleg.kostenart = Kostenart.findById(WartungRauchwarnmelderHhBerechnung.KOSTENART_NAME);
        rwmHhBeleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        rwmHhBeleg.persist();
        MietvertragKostenartZuordnung rwmVh = new MietvertragKostenartZuordnung();
        rwmVh.mietvertrag = vertrag;
        rwmVh.kostenart = Kostenart.findById(WartungRauchwarnmelderVhBerechnung.KOSTENART_NAME);
        rwmVh.kostenschluessel = Kostenschluessel.ANZAHL_RAUCHWARNMELDER;
        rwmVh.persist();
        Beleg rwmVhBeleg = new Beleg();
        rwmVhBeleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        rwmVhBeleg.betrag = new BigDecimal("4.00");
        rwmVhBeleg.kostenart = Kostenart.findById(WartungRauchwarnmelderVhBerechnung.KOSTENART_NAME);
        rwmVhBeleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        rwmVhBeleg.persist();
        MietvertragKostenartZuordnung wasserHh = new MietvertragKostenartZuordnung();
        wasserHh.mietvertrag = vertrag;
        wasserHh.kostenart = Kostenart.findById(WasserkostenHhBerechnung.KOSTENART_NAME);
        wasserHh.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        wasserHh.persist();
        Beleg wasserHhBeleg = new Beleg();
        wasserHhBeleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        wasserHhBeleg.betrag = new BigDecimal("9.50");
        wasserHhBeleg.kostenart = Kostenart.findById(WasserkostenHhBerechnung.KOSTENART_NAME);
        wasserHhBeleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        wasserHhBeleg.persist();
        MietvertragKostenartZuordnung wasser = new MietvertragKostenartZuordnung();
        wasser.mietvertrag = vertrag;
        wasser.kostenart = Kostenart.findById(WasserkostenVhBerechnung.KOSTENART_NAME);
        wasser.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        wasser.persist();
        Beleg wasserBeleg = new Beleg();
        wasserBeleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        wasserBeleg.betrag = new BigDecimal("2.50");
        wasserBeleg.kostenart = Kostenart.findById(WasserkostenVhBerechnung.KOSTENART_NAME);
        wasserBeleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        wasserBeleg.persist();
        MietvertragKostenartZuordnung abwasserHh = new MietvertragKostenartZuordnung();
        abwasserHh.mietvertrag = vertrag;
        abwasserHh.kostenart = Kostenart.findById(AbwasserkostenHhBerechnung.KOSTENART_NAME);
        abwasserHh.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        abwasserHh.persist();
        Beleg abwasserHhBeleg = new Beleg();
        abwasserHhBeleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        abwasserHhBeleg.betrag = new BigDecimal("9.75");
        abwasserHhBeleg.kostenart = Kostenart.findById(AbwasserkostenHhBerechnung.KOSTENART_NAME);
        abwasserHhBeleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        abwasserHhBeleg.persist();
        MietvertragKostenartZuordnung abwasser = new MietvertragKostenartZuordnung();
        abwasser.mietvertrag = vertrag;
        abwasser.kostenart = Kostenart.findById(AbwasserkostenVhBerechnung.KOSTENART_NAME);
        abwasser.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        abwasser.persist();
        Beleg abwasserBeleg = new Beleg();
        abwasserBeleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        abwasserBeleg.betrag = new BigDecimal("3.00");
        abwasserBeleg.kostenart = Kostenart.findById(AbwasserkostenVhBerechnung.KOSTENART_NAME);
        abwasserBeleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        abwasserBeleg.persist();

        AbrechnungErstellenService.Ergebnis ergebnis = erstellenService.erstellen(2025);
        assertEquals(AbrechnungErstellenStatus.OK, ergebnis.status());
        String protokoll = AbrechnungErstellenService.textAusBase64(ergebnis.protokolldatei());
        assertTrue(protokoll.contains("vorläufiger Kostenanteil:"));
        assertTrue(protokoll.contains("vorläufige Gesamtsumme Gebäudereinigung:"));
        assertTrue(protokoll.contains("Korrekturfaktor Gebäudereinigung:"));
        assertTrue(protokoll.contains("finaler Kostenanteil:"));
        assertTrue(protokoll.contains("finale Gesamtsumme Gebäudereinigung:"));
        assertTrue(protokoll.contains("Gebäudereinigung-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Allgemeinstrom-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Niederschlagswasser-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Müllabfuhr-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Strassenreinigung-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Grundsteuer-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Versicherungen-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Wartung Rauchwarnmelder HH-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Wartung Rauchwarnmelder VH-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Wasserkosten HH-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Wasserkosten VH-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Abwasserkosten HH-Berechnung abgeschlossen."));
        assertTrue(protokoll.contains("Abwasserkosten VH-Berechnung abgeschlossen."));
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
                        GebaeudereinigungBerechnung.ANTEIL_SKALA,
                        RoundingMode.HALF_UP);
    }

    /** Individuelle Bezugsgröße × Abrechnungsdauer / Abrechnungsjahrdauer (Wohneinheit-Gesamt). */
    private static BigDecimal zeitgewichtet(
            BigDecimal individuelle, int abrechnungsdauer, int jahresdauer) {
        return individuelle
                .multiply(BigDecimal.valueOf(abrechnungsdauer))
                .divide(
                        BigDecimal.valueOf(jahresdauer),
                        GebaeudereinigungBerechnung.ANTEIL_SKALA,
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

    private static MietvertragKostenartZuordnung zuordnung(Mietvertrag vertrag) {
        MietvertragKostenartZuordnung zeile = new MietvertragKostenartZuordnung();
        zeile.mietvertrag = vertrag;
        zeile.kostenart = Kostenart.findById(GebaeudereinigungBerechnung.KOSTENART_NAME);
        zeile.kostenschluessel = Kostenschluessel.WOHNEINHEIT;
        zeile.persist();
        return zeile;
    }

    private static MietvertragKostenartZuordnung zuordnungWohnflaeche(Mietvertrag vertrag) {
        MietvertragKostenartZuordnung zeile = new MietvertragKostenartZuordnung();
        zeile.mietvertrag = vertrag;
        zeile.kostenart = Kostenart.findById(GebaeudereinigungBerechnung.KOSTENART_NAME);
        zeile.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        zeile.persist();
        return zeile;
    }

    private static Beleg beleg(int jahr, String betrag) {
        Beleg beleg = new Beleg();
        beleg.abrechnungsjahr = Abrechnungsjahr.findById(jahr);
        beleg.betrag = new BigDecimal(betrag);
        beleg.kostenart = Kostenart.findById(GebaeudereinigungBerechnung.KOSTENART_NAME);
        beleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        beleg.persist();
        return beleg;
    }
}
