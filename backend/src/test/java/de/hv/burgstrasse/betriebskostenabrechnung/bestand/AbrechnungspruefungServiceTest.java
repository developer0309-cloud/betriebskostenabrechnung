package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AbrechnungspruefungServiceTest {
    @Inject
    AbrechnungspruefungService service;

    @Test
    void pruefungEnthaeltZwanzigPunkte() {
        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertEquals(2025, ergebnis.jahr());
        assertEquals(20, ergebnis.punkte().size());
        assertEquals(
                List.of(
                        AbrechnungspruefungService.CODE_ABRECHNUNGSJAHR,
                        AbrechnungspruefungService.CODE_VERTRAEGE_LUECKENLOS,
                        AbrechnungspruefungService.CODE_PERSONEN,
                        AbrechnungspruefungService.CODE_BELEGE,
                        AbrechnungspruefungService.CODE_VERTRAEGE_OHNE_UEBERLAPPUNG,
                        AbrechnungspruefungService.CODE_EINHEITEN_STAMMDATEN,
                        AbrechnungspruefungService.CODE_BELEGE_GUELTIG,
                        AbrechnungspruefungService.CODE_ALLGEMEINSTROM_SCHLUESSEL,
                        AbrechnungspruefungService.CODE_NIEDERSCHLAGSWASSER_SCHLUESSEL,
                        AbrechnungspruefungService.CODE_MUELLABFUHR_SCHLUESSEL,
                        AbrechnungspruefungService.CODE_STRASSENREINIGUNG_SCHLUESSEL,
                        AbrechnungspruefungService.CODE_GRUNDSTEUER_SCHLUESSEL,
                        AbrechnungspruefungService.CODE_VERSICHERUNGEN_SCHLUESSEL,
                        AbrechnungspruefungService.CODE_GEBAEUDEREINIGUNG_SCHLUESSEL,
                        AbrechnungspruefungService.CODE_WARTUNG_RAUCHWARNMELDER_HH_SCHLUESSEL,
                        AbrechnungspruefungService.CODE_WARTUNG_RAUCHWARNMELDER_VH_SCHLUESSEL,
                        AbrechnungspruefungService.CODE_WASSERKOSTEN_HH_SCHLUESSEL,
                        AbrechnungspruefungService.CODE_ABWASSERKOSTEN_HH_SCHLUESSEL,
                        AbrechnungspruefungService.CODE_WASSERKOSTEN_VH_SCHLUESSEL,
                        AbrechnungspruefungService.CODE_ABWASSERKOSTEN_VH_SCHLUESSEL),
                ergebnis.punkte().stream().map(AbrechnungspruefungService.Pruefpunkt::code).toList());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_ABRECHNUNGSJAHR).bestanden());
        assertFalse(punkt(ergebnis, AbrechnungspruefungService.CODE_BELEGE).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_BELEGE_GUELTIG).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_ALLGEMEINSTROM_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_NIEDERSCHLAGSWASSER_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_MUELLABFUHR_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_STRASSENREINIGUNG_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_GRUNDSTEUER_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_VERSICHERUNGEN_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_GEBAEUDEREINIGUNG_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_WARTUNG_RAUCHWARNMELDER_HH_SCHLUESSEL)
                .bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_WARTUNG_RAUCHWARNMELDER_VH_SCHLUESSEL)
                .bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_WASSERKOSTEN_HH_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_ABWASSERKOSTEN_HH_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_WASSERKOSTEN_VH_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_ABWASSERKOSTEN_VH_SCHLUESSEL).bestanden());
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    void unbekanntesJahrScheitert() {
        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(1999);
        assertFalse(punkt(ergebnis, AbrechnungspruefungService.CODE_ABRECHNUNGSJAHR).bestanden());
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void vollstaendigeDatenlageBesteht() {
        NatuerlichePerson person = person("Voll", "Ok");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9301", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "12.34", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
        assertEquals(1, ergebnis.mietvertraege().size());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_BELEGE).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_EINHEITEN_STAMMDATEN).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_BELEGE_GUELTIG).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_ALLGEMEINSTROM_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_NIEDERSCHLAGSWASSER_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_MUELLABFUHR_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_GRUNDSTEUER_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_VERSICHERUNGEN_SCHLUESSEL).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_GEBAEUDEREINIGUNG_SCHLUESSEL).bestanden());
    }

    @Test
    @TestTransaction
    void allgemeinstromMitPersonenBesteht() {
        NatuerlichePerson person = person("Pers", "Ok");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9310", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.PERSONEN);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_ALLGEMEINSTROM_SCHLUESSEL).bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void allgemeinstromMitUnzulaessigemSchluesselScheitert() {
        NatuerlichePerson person = person("Falsch", "Schluessel");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9311", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.DIREKT);
        zuordnung(vertrag, "BetriebsstromHzVH", Kostenschluessel.DIREKT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_ALLGEMEINSTROM_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("VH-EG-9311 → direkt"));
        assertFalse(punkt.hinweis().contains("BetriebsstromHzVH"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void niederschlagswasserMitMietflaecheBesteht() {
        NatuerlichePerson person = person("Nies", "Ok");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9320", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Niederschlagswasser", Kostenschluessel.MIETFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_NIEDERSCHLAGSWASSER_SCHLUESSEL).bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void niederschlagswasserMitWohnflaecheScheitert() {
        NatuerlichePerson person = person("Nies", "Wohn");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9322", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Niederschlagswasser", Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_NIEDERSCHLAGSWASSER_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("VH-EG-9322 → Wohnfläche"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void niederschlagswasserMitUnzulaessigemSchluesselScheitert() {
        NatuerlichePerson person = person("Nies", "Falsch");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9321", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Niederschlagswasser", Kostenschluessel.PERSONEN);
        zuordnung(vertrag, "BetriebsstromHzVH", Kostenschluessel.DIREKT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_NIEDERSCHLAGSWASSER_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("VH-EG-9321 → Personen"));
        assertFalse(punkt.hinweis().contains("BetriebsstromHzVH"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void muellabfuhrMitMietflaecheBesteht() {
        NatuerlichePerson person = person("Muell", "Ok");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9330", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Müllabfuhr", Kostenschluessel.MIETFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_MUELLABFUHR_SCHLUESSEL).bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void muellabfuhrMitUnzulaessigemSchluesselScheitert() {
        NatuerlichePerson person = person("Muell", "Falsch");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9331", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Müllabfuhr", Kostenschluessel.PERSONEN);
        zuordnung(vertrag, "BetriebsstromHzVH", Kostenschluessel.DIREKT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_MUELLABFUHR_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("VH-EG-9331 → Personen"));
        assertFalse(punkt.hinweis().contains("BetriebsstromHzVH"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void strassenreinigungMitMietflaecheBesteht() {
        NatuerlichePerson person = person("Strasse", "Ok");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9340", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Strassenreinigung", Kostenschluessel.MIETFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_STRASSENREINIGUNG_SCHLUESSEL).bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void strassenreinigungMitUnzulaessigemSchluesselScheitert() {
        NatuerlichePerson person = person("Strasse", "Falsch");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9341", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Strassenreinigung", Kostenschluessel.PERSONEN);
        zuordnung(vertrag, "BetriebsstromHzVH", Kostenschluessel.DIREKT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_STRASSENREINIGUNG_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("VH-EG-9341 → Personen"));
        assertFalse(punkt.hinweis().contains("BetriebsstromHzVH"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void grundsteuerMitMietflaecheBesteht() {
        NatuerlichePerson person = person("Grund", "Ok");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9350", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Grundsteuer", Kostenschluessel.MIETFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_GRUNDSTEUER_SCHLUESSEL).bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void grundsteuerMitUnzulaessigemSchluesselScheitert() {
        NatuerlichePerson person = person("Grund", "Falsch");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9351", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Grundsteuer", Kostenschluessel.PERSONEN);
        zuordnung(vertrag, "BetriebsstromHzVH", Kostenschluessel.DIREKT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_GRUNDSTEUER_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("VH-EG-9351 → Personen"));
        assertFalse(punkt.hinweis().contains("BetriebsstromHzVH"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void versicherungenMitMietflaecheBesteht() {
        NatuerlichePerson person = person("Vers", "Ok");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9360", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Versicherungen", Kostenschluessel.MIETFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_VERSICHERUNGEN_SCHLUESSEL).bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void versicherungenMitUnzulaessigemSchluesselScheitert() {
        NatuerlichePerson person = person("Vers", "Falsch");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9361", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Versicherungen", Kostenschluessel.PERSONEN);
        zuordnung(vertrag, "BetriebsstromHzVH", Kostenschluessel.DIREKT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_VERSICHERUNGEN_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("VH-EG-9361 → Personen"));
        assertFalse(punkt.hinweis().contains("BetriebsstromHzVH"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void gebaeudereinigungMitWohneinheitBesteht() {
        NatuerlichePerson person = person("Geb", "Ok");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9370", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Gebäudereinigung", Kostenschluessel.WOHNEINHEIT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_GEBAEUDEREINIGUNG_SCHLUESSEL).bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void gebaeudereinigungMitWohnflaecheBesteht() {
        NatuerlichePerson person = person("Geb", "Wohn");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9372", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Gebäudereinigung", Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_GEBAEUDEREINIGUNG_SCHLUESSEL).bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void gebaeudereinigungMitMietflaecheScheitert() {
        NatuerlichePerson person = person("Geb", "Miet");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9373", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Gebäudereinigung", Kostenschluessel.MIETFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_GEBAEUDEREINIGUNG_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("VH-EG-9373 → Mietfläche"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void gebaeudereinigungMitUnzulaessigemSchluesselScheitert() {
        NatuerlichePerson person = person("Geb", "Falsch");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9371", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Gebäudereinigung", Kostenschluessel.PERSONEN);
        zuordnung(vertrag, "BetriebsstromHzVH", Kostenschluessel.DIREKT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_GEBAEUDEREINIGUNG_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("VH-EG-9371 → Personen"));
        assertFalse(punkt.hinweis().contains("BetriebsstromHzVH"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void wartungRauchwarnmelderHhMitAnzahlBesteht() {
        NatuerlichePerson person = person("Rwm", "HhOk");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9380", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(
                vertrag,
                "Wartung Rauchwarnmelder HH",
                Kostenschluessel.ANZAHL_RAUCHWARNMELDER);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_WARTUNG_RAUCHWARNMELDER_HH_SCHLUESSEL)
                .bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void wartungRauchwarnmelderVhMitAnzahlBesteht() {
        NatuerlichePerson person = person("Rwm", "VhOk");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9381", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(
                vertrag,
                "Wartung Rauchwarnmelder VH",
                Kostenschluessel.ANZAHL_RAUCHWARNMELDER);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_WARTUNG_RAUCHWARNMELDER_VH_SCHLUESSEL)
                .bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void wartungRauchwarnmelderHhMitWohnflaecheBesteht() {
        NatuerlichePerson person = person("Rwm", "HhWohn");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9384", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Wartung Rauchwarnmelder HH", Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_WARTUNG_RAUCHWARNMELDER_HH_SCHLUESSEL)
                .bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void wartungRauchwarnmelderVhMitWohnflaecheBesteht() {
        NatuerlichePerson person = person("Rwm", "VhWohn");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9385", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Wartung Rauchwarnmelder VH", Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_WARTUNG_RAUCHWARNMELDER_VH_SCHLUESSEL)
                .bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void wartungRauchwarnmelderHhMitUnzulaessigemSchluesselScheitert() {
        NatuerlichePerson person = person("Rwm", "HhFalsch");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9382", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Wartung Rauchwarnmelder HH", Kostenschluessel.MIETFLAECHE);
        zuordnung(vertrag, "BetriebsstromHzVH", Kostenschluessel.DIREKT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_WARTUNG_RAUCHWARNMELDER_HH_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("VH-EG-9382 → Mietfläche"));
        assertFalse(punkt.hinweis().contains("BetriebsstromHzVH"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void wartungRauchwarnmelderVhMitUnzulaessigemSchluesselScheitert() {
        NatuerlichePerson person = person("Rwm", "VhFalsch");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9383", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Wartung Rauchwarnmelder VH", Kostenschluessel.PERSONEN);
        zuordnung(vertrag, "BetriebsstromHzVH", Kostenschluessel.DIREKT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_WARTUNG_RAUCHWARNMELDER_VH_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("VH-EG-9383 → Personen"));
        assertFalse(punkt.hinweis().contains("BetriebsstromHzVH"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void wasserkostenHhMitWohnflaecheBesteht() {
        NatuerlichePerson person = person("WasHh", "Ok");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "HH-1.OG-9394", 7L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Wasserkosten HH", Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_WASSERKOSTEN_HH_SCHLUESSEL)
                .bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void wasserkostenHhMitUnzulaessigemSchluesselScheitert() {
        NatuerlichePerson person = person("WasHh", "Falsch");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "HH-1.OG-9395", 7L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Wasserkosten HH", Kostenschluessel.MIETFLAECHE);
        zuordnung(vertrag, "BetriebsstromHzHH", Kostenschluessel.DIREKT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_WASSERKOSTEN_HH_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("HH-1.OG-9395 → Mietfläche"));
        assertFalse(punkt.hinweis().contains("BetriebsstromHzHH"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void abwasserkostenHhMitWohnflaecheBesteht() {
        NatuerlichePerson person = person("AbwHh", "Ok");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "HH-1.OG-9396", 7L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Abwasserkosten HH", Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_ABWASSERKOSTEN_HH_SCHLUESSEL)
                .bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void abwasserkostenHhMitUnzulaessigemSchluesselScheitert() {
        NatuerlichePerson person = person("AbwHh", "Falsch");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "HH-1.OG-9397", 7L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Abwasserkosten HH", Kostenschluessel.PERSONEN);
        zuordnung(vertrag, "BetriebsstromHzHH", Kostenschluessel.DIREKT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_ABWASSERKOSTEN_HH_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("HH-1.OG-9397 → Personen"));
        assertFalse(punkt.hinweis().contains("BetriebsstromHzHH"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void wasserkostenVhMitWohnflaecheBesteht() {
        NatuerlichePerson person = person("Was", "Ok");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9390", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Wasserkosten VH", Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_WASSERKOSTEN_VH_SCHLUESSEL)
                .bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void wasserkostenVhMitUnzulaessigemSchluesselScheitert() {
        NatuerlichePerson person = person("Was", "Falsch");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9391", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Wasserkosten VH", Kostenschluessel.MIETFLAECHE);
        zuordnung(vertrag, "BetriebsstromHzVH", Kostenschluessel.DIREKT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_WASSERKOSTEN_VH_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("VH-EG-9391 → Mietfläche"));
        assertFalse(punkt.hinweis().contains("BetriebsstromHzVH"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void abwasserkostenVhMitWohnflaecheBesteht() {
        NatuerlichePerson person = person("Abw", "Ok");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9392", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Abwasserkosten VH", Kostenschluessel.WOHNFLAECHE);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_ABWASSERKOSTEN_VH_SCHLUESSEL)
                .bestanden());
        assertTrue(ergebnis.abrechnungMoeglich(), () -> ergebnis.punkte().toString());
    }

    @Test
    @TestTransaction
    void abwasserkostenVhMitUnzulaessigemSchluesselScheitert() {
        NatuerlichePerson person = person("Abw", "Falsch");
        Mieter mieter = mieter(person);
        Mietvertrag vertrag = vertrag(
                "VH-EG-9393", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        zuordnung(vertrag, "Allgemeinstrom", Kostenschluessel.WOHNFLAECHE);
        zuordnung(vertrag, "Abwasserkosten VH", Kostenschluessel.PERSONEN);
        zuordnung(vertrag, "BetriebsstromHzVH", Kostenschluessel.DIREKT);
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        AbrechnungspruefungService.Pruefpunkt punkt =
                punkt(ergebnis, AbrechnungspruefungService.CODE_ABWASSERKOSTEN_VH_SCHLUESSEL);
        assertFalse(punkt.bestanden());
        assertTrue(punkt.hinweis().contains("VH-EG-9393 → Personen"));
        assertFalse(punkt.hinweis().contains("BetriebsstromHzVH"));
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void lueckeZwischenVertraegenJeEinheitScheitert() {
        NatuerlichePerson person = person("Luecke", "Test");
        Mieter mieter = mieter(person);
        vertrag("VH-EG-9102", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31));
        vertrag("VH-EG-9103", 1L, mieter, LocalDate.of(2025, 5, 1), LocalDate.of(2025, 12, 31));
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertFalse(punkt(ergebnis, AbrechnungspruefungService.CODE_VERTRAEGE_LUECKENLOS).bestanden());
        assertTrue(punkt(ergebnis, AbrechnungspruefungService.CODE_VERTRAEGE_OHNE_UEBERLAPPUNG).bestanden());
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    @TestTransaction
    void ueberlappendeVertraegeWerdenGemeldet() {
        NatuerlichePerson person = person("Ueber", "Lapp");
        Mieter mieter = mieter(person);
        Mietvertrag links = vertrag("VH-EG-9401", 1L, mieter, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30));
        Mietvertrag rechts = vertrag("VH-EG-9402", 1L, mieter, LocalDate.of(2025, 6, 1), LocalDate.of(2025, 12, 31));
        beleg(2025, "1.00", "Allgemeinstrom", Kostenkennzeichen.INDIREKT, null);

        List<String> konflikte = AbrechnungspruefungService.ueberlappendeVertraege(List.of(links, rechts));
        assertFalse(konflikte.isEmpty());

        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(2025);
        assertFalse(punkt(ergebnis, AbrechnungspruefungService.CODE_VERTRAEGE_OHNE_UEBERLAPPUNG).bestanden());
        assertFalse(ergebnis.abrechnungMoeglich());
    }

    @Test
    void lueckenErkennungOhnePersistenz() {
        assertTrue(AbrechnungspruefungService.lueckenJeMieteinheit(2025, List.of()).isEmpty());
        assertTrue(AbrechnungspruefungService.ueberlappendeVertraege(List.of()).isEmpty());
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

    private static Beleg beleg(
            int jahr, String betrag, String kostenart, Kostenkennzeichen kennzeichen, Mieter mieter) {
        Beleg beleg = new Beleg();
        beleg.abrechnungsjahr = Abrechnungsjahr.findById(jahr);
        beleg.betrag = new BigDecimal(betrag);
        beleg.kostenart = Kostenart.findById(kostenart);
        beleg.kennzeichen = kennzeichen;
        beleg.mieter = mieter;
        beleg.persist();
        return beleg;
    }

    private static MietvertragKostenartZuordnung zuordnung(
            Mietvertrag vertrag, String kostenart, Kostenschluessel schluessel) {
        MietvertragKostenartZuordnung zeile = new MietvertragKostenartZuordnung();
        zeile.mietvertrag = vertrag;
        zeile.kostenart = Kostenart.findById(kostenart);
        zeile.kostenschluessel = schluessel;
        zeile.persist();
        return zeile;
    }

    private static AbrechnungspruefungService.Pruefpunkt punkt(
            AbrechnungspruefungService.Ergebnis ergebnis, String code) {
        return ergebnis.punkte().stream()
                .filter(zeile -> zeile.code().equals(code))
                .findFirst()
                .orElseThrow();
    }
}
