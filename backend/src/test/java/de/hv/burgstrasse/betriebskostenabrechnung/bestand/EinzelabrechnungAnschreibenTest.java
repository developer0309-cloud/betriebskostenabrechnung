package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class EinzelabrechnungAnschreibenTest {
    @Test
    void briefanredeSortiertFrauHerrOhneUndFallback() {
        Abrechnungsdaten.Vertrag vertrag = new Abrechnungsdaten.Vertrag("HH-1", "X", "HH · 1. OG");
        Mietvertrag stamm = new Mietvertrag();
        Mieter mieter = new Mieter();
        mieter.personen = List.of(
                person(Anrede.HERR, "Bert", "Schmidt"),
                person(Anrede.FRAU, "Anna", "Müller"),
                person(null, "Clara", "Meier"),
                person(Anrede.FRAU, "Zora", "Abel"));
        stamm.mieter = mieter;
        vertrag.uebernehmeStammdaten(stamm);

        assertEquals(
                List.of(
                        "Sehr geehrte Frau Abel,",
                        "sehr geehrte Frau Müller,",
                        "sehr geehrter Herr Schmidt,",
                        "sehr geehrte/r Meier,"),
                EinzelabrechnungAnschreiben.briefanredeZeilen(vertrag));
    }

    @Test
    void briefanredeOhnePersonenIstDamenUndHerren() {
        Abrechnungsdaten.Vertrag vertrag = new Abrechnungsdaten.Vertrag("X", "Niemand", "EG");
        assertEquals(
                List.of("Sehr geehrte Damen und Herren,"),
                EinzelabrechnungAnschreiben.briefanredeZeilen(vertrag));
    }

    @Test
    void vorlageJeNachSaldoUndPlatzhalter() {
        Abrechnungsdaten daten = new Abrechnungsdaten(2025);
        daten.erfasse(
                "Wasserkosten HH",
                "HH-1",
                "Anna Test, Bert Schmidt",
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
        assertEquals("/templates/nachzahlung.md", EinzelabrechnungAnschreiben.vorlageRessource(vertrag));
        String nachzahlung = EinzelabrechnungAnschreiben.ersetzePlatzhalter(
                "Jahr <Abrechnungsjahr>; KA <Kostenanteil>; VZ <Vorauszahlungen>; NZ <Nachzahlung>;"
                        + " Frist [Erstelldatum + 14 Tage]; Mieter [Mieter]",
                daten,
                vertrag,
                LocalDate.of(2026, 12, 14));
        assertTrue(nachzahlung.contains("Jahr 2025"));
        assertTrue(nachzahlung.contains("KA 40,00"));
        assertTrue(nachzahlung.contains("VZ 25,00"));
        assertTrue(nachzahlung.contains("NZ 15,00"));
        assertTrue(nachzahlung.contains("Frist 28.12.2026"));
        assertTrue(nachzahlung.contains("Mieter Anna Test, Bert Schmidt"));

        vertrag.setVorauszahlung(new BigDecimal("55.00"));
        assertEquals("/templates/gutschrift.md", EinzelabrechnungAnschreiben.vorlageRessource(vertrag));
        String gutschrift = EinzelabrechnungAnschreiben.ersetzePlatzhalter(
                "GS <Gutschrift>", daten, vertrag, LocalDate.of(2026, 12, 14));
        assertEquals("GS 15,00", gutschrift);

        vertrag.setVorauszahlung(new BigDecimal("40.00"));
        assertEquals("/templates/ausgeglichen.md", EinzelabrechnungAnschreiben.vorlageRessource(vertrag));
    }

    private static NatuerlichePerson person(Anrede anrede, String vorname, String nachname) {
        NatuerlichePerson person = new NatuerlichePerson();
        person.anrede = anrede;
        person.vorname = vorname;
        person.nachname = nachname;
        return person;
    }
}
