package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AbrechnungsdatenTest {
    @Inject
    ObjectMapper objectMapper;

    @Inject
    WasserkostenHhBerechnung wasserkostenHhBerechnung;

    @Test
    void jsonRoundtripErhaeltStruktur() throws Exception {
        Abrechnungsdaten original = new Abrechnungsdaten(2025);
        original.erfasse(
                "Wasserkosten HH",
                "HH-1.OG-1",
                "Anna Test",
                "HH · 1. OG",
                "Wohnfläche",
                new BigDecimal("44.39"),
                365,
                new BigDecimal("128.73"),
                365,
                new BigDecimal("50.00"),
                new BigDecimal("12.3456789012"),
                new BigDecimal("12.3456789012"),
                BigDecimal.ONE.setScale(10),
                new BigDecimal("12.35"));
        original.getVertraege().get(0).setVorauszahlung(new BigDecimal("1200.00"));

        String json = objectMapper.writeValueAsString(original);
        assertTrue(json.contains("\"abrechnungsjahr\":2025"));
        assertTrue(json.contains("umlagenNachKostenart"));
        assertTrue(json.contains("umgelegtNachKostenart"));
        assertTrue(json.contains("vertraege"));
        assertTrue(json.contains("vorlaeufigeGesamtsumme"));
        assertTrue(json.contains("vorauszahlung"));

        Abrechnungsdaten gelesen = objectMapper.readValue(json, Abrechnungsdaten.class);
        assertEquals(2025, gelesen.getAbrechnungsjahr());
        assertEquals(365, gelesen.getJahresdauer());
        assertEquals(LocalDate.of(2025, 1, 1), gelesen.getZeitraum().von());
        assertEquals(LocalDate.of(2025, 12, 31), gelesen.getZeitraum().bis());
        assertEquals(0, gelesen.getUmlagenNachKostenart().get("Wasserkosten HH").compareTo(new BigDecimal("50.00")));
        assertEquals(0, gelesen.getUmgelegtNachKostenart().get("Wasserkosten HH").compareTo(new BigDecimal("12.35")));
        assertEquals(1, gelesen.getVertraege().size());
        Abrechnungsdaten.Vertrag vertrag = gelesen.getVertraege().get(0);
        assertEquals("HH-1.OG-1", vertrag.getMietvertragId());
        assertEquals("Anna Test", vertrag.getMieter());
        assertEquals("HH · 1. OG", vertrag.getMieteinheit());
        assertEquals(0, vertrag.getVorauszahlung().compareTo(new BigDecimal("1200.00")));
        assertEquals(1, vertrag.getKostenarten().size());
        Abrechnungsdaten.KostenartUmlage umlage = vertrag.getKostenarten().get(0);
        assertEquals("Wohnfläche", umlage.umlageschluessel());
        assertEquals(0, umlage.finalerKostenanteil().compareTo(new BigDecimal("12.35")));
    }

    @Test
    @TestTransaction
    void berechnungFuelltAbrechnungsdatenVollstaendig() {
        NatuerlichePerson person = new NatuerlichePerson();
        person.vorname = "Daten";
        person.nachname = "Sammeln";
        person.persist();
        Mieter mieter = new Mieter();
        mieter.personen.add(person);
        mieter.persist();
        Mietvertrag vertrag = new Mietvertrag();
        vertrag.id = "HH-1.OG-9901";
        vertrag.mieteinheit = Mieteinheit.findById(7L);
        vertrag.mieter = mieter;
        vertrag.vertragsbeginn = LocalDate.of(2025, 1, 1);
        vertrag.vertragsende = LocalDate.of(2025, 12, 31);
        vertrag.erstelltAm = LocalDate.of(2025, 1, 1);
        vertrag.persist();
        MietvertragKostenartZuordnung zeile = new MietvertragKostenartZuordnung();
        zeile.mietvertrag = vertrag;
        zeile.kostenart = Kostenart.findById(WasserkostenHhBerechnung.KOSTENART_NAME);
        zeile.kostenschluessel = Kostenschluessel.WOHNFLAECHE;
        zeile.persist();
        Beleg beleg = new Beleg();
        beleg.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        beleg.betrag = new BigDecimal("50.00");
        beleg.kostenart = Kostenart.findById(WasserkostenHhBerechnung.KOSTENART_NAME);
        beleg.kennzeichen = Kostenkennzeichen.INDIREKT;
        beleg.persist();
        Betriebskostenvorauszahlung vorauszahlung = new Betriebskostenvorauszahlung();
        vorauszahlung.mieter = mieter;
        vorauszahlung.abrechnungsjahr = Abrechnungsjahr.findById(2025);
        vorauszahlung.betrag = new BigDecimal("900.00");
        vorauszahlung.persist();

        java.util.List<Mietvertrag> aktive = AbrechnungErstellenService.aktiveMietvertraegeImJahr(2025);
        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        wasserkostenHhBerechnung.berechnen(2025, new Protokoll(), aktive, daten);
        daten.erfasseVorauszahlungen(aktive);

        assertEquals(2025, daten.getAbrechnungsjahr());
        assertEquals(365, daten.getJahresdauer());
        BigDecimal umgelegtHh = daten.getUmgelegtNachKostenart().get("Wasserkosten HH");
        assertTrue(umgelegtHh.compareTo(BigDecimal.ZERO) > 0);
        // Rest Beleg − Umgelegt fachlich über Direkte Kosten → Belegsumme = umgelegter Betrag
        assertEquals(0, daten.getUmlagenNachKostenart().get("Wasserkosten HH").compareTo(umgelegtHh));
        assertTrue(umgelegtHh.compareTo(new BigDecimal("50.00")) < 0);
        assertEquals(1, daten.getVertraege().size());
        Abrechnungsdaten.Vertrag vertragDaten = daten.getVertraege().get(0);
        assertEquals("HH-1.OG-9901", vertragDaten.getMietvertragId());
        assertNotNull(vertragDaten.getMieter());
        assertTrue(vertragDaten.getMieteinheit().contains("HH"));
        assertEquals(0, vertragDaten.getVorauszahlung().compareTo(new BigDecimal("900.00")));
        assertEquals(LocalDate.of(2025, 1, 1), vertragDaten.getVon());
        assertEquals(LocalDate.of(2025, 12, 31), vertragDaten.getBis());
        assertNotNull(vertragDaten.getWohnflaeche());
        assertNotNull(vertragDaten.getGebaeudeId());
        assertNotNull(vertragDaten.getMieteinheitId());
        assertEquals("DSN", vertragDaten.getMieterKuerzel()); // Daten Sammeln
        assertEquals("1. OG", vertragDaten.getMieteinheitBezeichnung());
        assertEquals("1. OG DSN", vertragDaten.kostenverteilungSpaltenkopf());
        assertEquals(1, vertragDaten.getKostenarten().size());
        Abrechnungsdaten.KostenartUmlage umlage = vertragDaten.getKostenarten().get(0);
        assertEquals("Wasserkosten HH", umlage.kostenart());
        assertEquals("Wohnfläche", umlage.umlageschluessel());
        assertEquals(0, umlage.individuelleBezugsgröße().compareTo(new BigDecimal("44.39")));
        assertEquals(365, umlage.abrechnungsdauer());
        assertEquals(0, umlage.gesamtbezugsgröße().compareTo(new BigDecimal("128.73")));
        assertEquals(365, umlage.abrechnungsjahrdauer());
        assertEquals(0, umlage.belegbetrag().compareTo(new BigDecimal("50.00")));
        assertNotNull(umlage.vorlaeufigerKostenanteil());
        assertNotNull(umlage.vorlaeufigeGesamtsumme());
        assertNotNull(umlage.korrekturfaktor());
        assertEquals(2, umlage.finalerKostenanteil().scale());
        assertTrue(umlage.finalerKostenanteil().compareTo(BigDecimal.ZERO) > 0);
    }
}
