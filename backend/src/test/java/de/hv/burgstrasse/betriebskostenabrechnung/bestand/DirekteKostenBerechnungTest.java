package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

@QuarkusTest
class DirekteKostenBerechnungTest {
    @Inject
    DirekteKostenBerechnung berechnung;

    @Test
    void katalognameIstDirekteKosten() {
        assertEquals("Direkte Kosten", DirekteKostenBerechnung.KOSTENART_NAME);
    }

    @Test
    @TestTransaction
    void ohneBelegeBleibtUmlageLeer() {
        Protokoll protokoll = new Protokoll();
        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        berechnung.berechnen(2025, protokoll, List.of(), daten);
        assertTrue(daten.getUmlagenNachKostenart().isEmpty());
        assertTrue(protokoll.text().contains("keine abrechnungsrelevanten direkten Belege"));
    }

    @Test
    @TestTransaction
    void nichtRelevanteDirekteBelegeWerdenIgnoriert() {
        Mieter mieter = mieter(person("Ignor", "Direkt"));
        Beleg beleg = direkterBeleg(2025, "30.00", mieter);
        beleg.abrechnungsrelevant = false;
        Protokoll protokoll = new Protokoll();
        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        berechnung.berechnen(2025, protokoll, List.of(), daten);
        assertTrue(daten.getUmlagenNachKostenart().isEmpty());
        assertTrue(protokoll.text().contains("keine abrechnungsrelevanten direkten Belege"));
    }

    @Test
    @TestTransaction
    void direkteKostenWerdenDemVertragDesMietersZugeordnet() {
        NatuerlichePerson person = person("Clara", "Direkt");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9901", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        direkterBeleg(2025, "40.00", mieter);
        direkterBeleg(2025, "10.00", mieter);

        Protokoll protokoll = new Protokoll();
        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        List<Mietvertrag> aktive = AbrechnungErstellenService.aktiveMietvertraegeImJahr(2025);
        berechnung.berechnen(2025, protokoll, aktive, daten);

        assertEquals(0, daten.getUmlagenNachKostenart().get("Direkte Kosten").compareTo(new BigDecimal("50.00")));
        assertEquals(0, daten.getUmgelegtNachKostenart().get("Direkte Kosten").compareTo(new BigDecimal("50.00")));
        Abrechnungsdaten.Vertrag vertragDaten = daten.getVertraege().stream()
                .filter(zeile -> "VH-EG-9901".equals(zeile.getMietvertragId()))
                .findFirst()
                .orElseThrow();
        assertEquals(0, vertragDaten.summeFinalerKostenanteile().compareTo(new BigDecimal("50.00")));
        Abrechnungsdaten.KostenartUmlage umlage = vertragDaten.getKostenarten().get(0);
        assertEquals("Direkte Kosten", umlage.kostenart());
        assertEquals("direkt", umlage.umlageschluessel());
        assertEquals(0, umlage.belegbetrag().compareTo(new BigDecimal("50.00")));
        assertEquals(0, umlage.finalerKostenanteil().compareTo(new BigDecimal("50.00")));
        assertTrue(protokoll.text().contains("Direkte Kosten Belegbetrag: 50.00 EUR"));
        assertTrue(protokoll.text().contains("MV VH-EG-9901"));
    }

    @Test
    @TestTransaction
    void negativerDirektbetragWirdVerrechnet() {
        Mieter mieter = mieter(person("Negativ", "Direkt"));
        vertrag("VH-EG-9902", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        direkterBeleg(2025, "20.00", mieter);
        direkterBeleg(2025, "-5.00", mieter);

        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        berechnung.berechnen(
                2025, new Protokoll(), AbrechnungErstellenService.aktiveMietvertraegeImJahr(2025), daten);

        assertEquals(0, daten.getUmlagenNachKostenart().get("Direkte Kosten").compareTo(new BigDecimal("15.00")));
        assertEquals(0, daten.getUmgelegtNachKostenart().get("Direkte Kosten").compareTo(new BigDecimal("15.00")));
    }

    @Test
    @TestTransaction
    void mieterOhneAktivenVertragWirft() {
        Mieter mieter = mieter(person("Ohne", "Vertrag"));
        direkterBeleg(2025, "10.00", mieter);
        Protokoll protokoll = new Protokoll();
        IllegalStateException fehler = assertThrows(
                IllegalStateException.class,
                () -> berechnung.berechnen(2025, protokoll, List.of(), new Abrechnungsdaten(2025)));
        assertTrue(fehler.getMessage().contains("Kein aktiver Mietvertrag"));
        assertTrue(protokoll.text().contains("Kein aktiver Mietvertrag"));
    }

    private static NatuerlichePerson person(String vorname, String nachname) {
        NatuerlichePerson person = new NatuerlichePerson();
        person.vorname = vorname;
        person.nachname = nachname;
        person.persist();
        return person;
    }

    private static Mieter mieter(NatuerlichePerson person) {
        Mieter mieter = new Mieter();
        mieter.personen.add(person);
        mieter.persist();
        return mieter;
    }

    private static Mietvertrag vertrag(
            String id, Long mieteinheitId, Mieter mieter, LocalDate von, LocalDate bis) {
        Mietvertrag vertrag = new Mietvertrag();
        vertrag.id = id;
        vertrag.mieteinheit = Mieteinheit.findById(mieteinheitId);
        vertrag.mieter = mieter;
        vertrag.vertragsbeginn = von;
        vertrag.vertragsende = bis;
        vertrag.erstelltAm = von;
        vertrag.persist();
        return vertrag;
    }

    private static Beleg direkterBeleg(int jahr, String betrag, Mieter mieter) {
        Beleg beleg = new Beleg();
        beleg.abrechnungsjahr = Abrechnungsjahr.findById(jahr);
        beleg.betrag = new BigDecimal(betrag);
        beleg.kennzeichen = Kostenkennzeichen.DIREKT;
        beleg.abrechnungsrelevant = true;
        beleg.mieter = mieter;
        beleg.persist();
        return beleg;
    }
}
