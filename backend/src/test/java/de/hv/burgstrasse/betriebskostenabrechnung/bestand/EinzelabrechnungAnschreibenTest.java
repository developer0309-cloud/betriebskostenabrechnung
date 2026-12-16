package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

    private static NatuerlichePerson person(Anrede anrede, String vorname, String nachname) {
        NatuerlichePerson person = new NatuerlichePerson();
        person.anrede = anrede;
        person.vorname = vorname;
        person.nachname = nachname;
        return person;
    }
}
