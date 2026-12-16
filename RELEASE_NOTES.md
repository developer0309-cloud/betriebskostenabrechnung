# Release Notes

Versionierung nach SemVer.

## 0.7.0

- Natürliche Person: optionale Anrede Herr/Frau (Anlage, Änderung, Übersicht; Persistenz mit Check-Constraint).
- Abrechnungs-PDF: Titelseite (A4-Hochformat) als erste Seite mit Jahr, Objekt Burgstraße 37 / Frankfurt, Zeitraum, Erstelldatum und Absender Christine Weiler / info@hv-burgstrasse.de.
- Abrechnungs-PDF: je relevante Mietvertrag eine Seite „Einzelabrechnung“ (Sortierung wie Bestand → Verträge; Kopf Wohneinheit, Mieter, Nutzungszeitraum = Schnitt Abrechnungsjahr ∩ Mietvertragsgültigkeit inkl. Tageszahl in Klammern; Abrechnungszeitraum inkl. Jahrestage; Tabelle der umgelegten Kostenarten mit Betrag, Schlüssel, Bezugsgrößen, unkorregiertem Kostenteil, Korrekturfaktor, Kostenanteil und Summenzeile; Gesamtbezugsgröße mit 7 Nachkommastellen; darunter Kacheln Vorauszahlungen, Kostenanteil und Differenz als Nachzahlung/Gutschrift).
- Vor jeder Einzelabrechnung ein Anschreiben im A4-Hochformat für Briefkuvert mit Sichtfenster DIN 680 (Adressfeld DIN 5008 Form B): Absender Christine Weiler / Postfach 1213 / Bad Vilbel / info@hv-burgstrasse.de, Empfänger = Mieternamen aus dem Vertrag, Anschrift Burgstrasse 37, 60316 Frankfurt am Main, Datum der Abrechnungserstellung; Überschrift „Betriebs-/Nebenkostenabrechnung für das Jahr {Jahr}“ plus Lagezeile PLZ/Ort, Burgstraße 37, Gebäudebeschreibung und Mieteinheit-Bezeichnung; Briefanrede je Person (Frau vor Herr vor ohne Anrede, dann Nachname; erste Zeile „Sehr geehrte(r)“, weitere „sehr geehrte(r)“; ohne Anrede Fallback „geehrte/r“ + Nachname); Textteil aus Vorlagen `templates/nachzahlung.md`, `gutschrift.md` bzw. `ausgeglichen.md` je Saldo, mit Platzhaltern und Ergebnistabelle.
- Mieter-Erläuterung zum Kostenanteil (`docs/kostenanteil-berechnung-mieter.md`) als PDF-Anhang im A4-Hochformat; Kontakt `info@hv-burgstrasse.de`.
- Fußzeile aller PDF-Seiten mit App-Version und Erstellungsdatum (tt.MM.yyyy).
- Login: Passwort-Feld exakt so breit wie Benutzername-Feld.

## 0.6.0

- Kostenarten Wasserkosten/Abwasserkosten VH und HH inkl. Beschreibungen; Konstanten WFlVH und WFlHH.
- Abrechnungsprüfung: Umlagen dieser Kostenarten nur Wohnfläche; Seed-Umlagen Vorderhaus.
- Berechnungen Wasserkosten/Abwasserkosten VH (Gesamtbezugsgröße WFlVH) und HH (WFlHH, Korrekturfaktor 1,0), verdrahtet in der Abrechnungserstellung.
- Umlage-Dialog: lange Kostenart-/Schlüssel-Beschreibungen umbrechen.
- Abrechnungs-PDF Deckblatt „01 Gesamtergebnis“ im A4-Querformat inkl. Tabelle Abrechnung je Mietverhältnis (Ergebnis: Nachzahlung/Gutschrift); Seite 2 „02 Kostenverteilung“ (Querformat, Kostenarten alphabetisch mit Gesamt, Umgelegt, Saldo und Spalten je Mietvertrag: Einheiten-ID wie UI + Mieterkürzel; Wasserkosten HH und Abwasserkosten HH: Kostenarten-Rest nach Umlage = 0, fachlich über Direkte Kosten); Seite 3 „03 Prüfungen“ (Querformat analog Vorlage: KPI-Kacheln inkl. Offene Betriebskosten sowie Rechnerische Abstimmung mit Kostenverteilung, Abrechnungssaldo und Kontrollrechnung; Wasserkosten/Abwasserkosten-HH-Saldo stets 0).
- Beleg-Kennzeichen abrechnungsrelevant (Ja/Nein), Bestand und Erfassung standardmäßig Ja; pflegbar in Erfassung und Änderung.
- Optionale Hauszuordnung am Beleg entfernt (Flyway V52); Belege-Übersicht und Pflege ohne Hausfeld.
- Belege-Übersicht: Dialog unter Kostenbelege, sortiert nach Abrechnungsjahr, indirekt vor direkt, Kostenart bzw. Bemerkung, dann Mieter; Beträge sichtbar; Jahressumme nur aus abrechnungsrelevanten Beträgen.
- Direkte Kosten (abrechnungsrelevante DIREKT-Belege) in Abrechnungsdaten und Deckblatt: Summe je Mieter, Schlüssel `direkt`, fließen in Betriebskosten/Umgelegt und Kostenanteil je Mietverhältnis.

## 0.5.0

- Kompakte UI-Dichte (`compact.css`): verdichtete Schrift, Abstände und PrimeReact-Komponenten für ~1366px-Laptops; App-Shell nutzt CSS-Variablen.
- Umlagen-Übersicht: API und Dialog über alle Mietverträge, gruppiert nach Mieteinheit, Von und Mieter.
- Abbrechen bei Bearbeitung von Mietverträgen und Belegen; Übersicht-Button linksbündig unter dem Vertragsformular.

## 0.4.0

- Katalog Konstanten (Kürzel, Beschreibung, Wert): LFl, MFl, RWMHH, RWMVH, WFl. Seed aus Bestand (Flyway V15, bereinigt V31, MFl/WFl in V32, RWMHH/RWMVH in V36). Umlagen Grundsteuer/Müllabfuhr/Niederschlagswasser/Strassenreinigung/Versicherungen → Mietfläche (V33); Gebäudereinigung kurzzeitig Mietfläche (V34), wieder Wohneinheit (V35). Read-only-Liste unter Katalog.
- Navigation gruppiert (Einheiten, Bestand, Kosten, Katalog) mit responsiver Sidebar; Menubar-Kontrast bei aktivem Untermenü.

## 0.3.0

- Domänenmodell Häuser: Parkplätze entfallen. Gebäude (Haus) hat Kürzel und Beschreibung. Belege sind optional einem Haus zuordenbar. Bestehende Daten werden per Flyway (V9) migriert. Belege mit Kostenarten auf HH/VH erhalten per V10 automatisch die Hauszuordnung.
- Mietvertrags-Identifikation endet mit fortlaufender Nummer statt Erstelldatum (`<Gebäudekürzel>-<Mieteinheit-ID>-<Nummer>`, global). Bestehende Verträge werden per Flyway (V11) umbenannt.
- Betriebskostenvorauszahlung ist eigenes Aggregat am Mieter (Jahr, Betrag). Nicht mehr am Mietvertrag. Bestehende Jahreswerte werden per Flyway (V12) zum Mieter migriert. Eigene Oberfläche zum Erfassen, Ändern und Löschen.
- Abrechnungsjahr als Katalog (2025, 2026; 1.1.–31.12.). Vorauszahlung verweist darauf (Flyway V13). Read-only-Liste und Auswahl im Vorauszahlungsformular.
- Beleg ohne Valutadatum: obligates Abrechnungsjahr (Flyway V14, Jahr aus bisherigem Valutadatum).
- Navigation: Mieteinheiten als erster Menüpunkt.

## 0.2.0

- CRUD für Belege im Bereich Kosten: Valutadatum, Betrag, optionale Beschreibung, Kostenart und Kennzeichen direkt oder indirekt. Direkte Belege haben fest die Kostenart Direkte Kosten und einen Mieter. Indirekte Belege haben eine der übrigen Kostenarten. Die Identifikation entsteht bei der Anlage.

## 0.1.0

Erste lokale Fassung.

- Anmeldung mit Benutzername und Passwort aus `application.yml`. Die Sitzung läuft über JWT.
- Seed der Liegenschaft Burgstraße 37: Vorderhaus (VH), Hinterhaus (HH), Mieteinheiten mit Wohnfläche und Rauchwarnmeldern, Parkplätze 1 bis 4.
- CRUD für natürliche Personen, Mieter und Mietverträge. Am Mietvertrag wird je Kalenderjahr die geleistete Betriebskostenvorauszahlung erfasst. Mieteinheiten nur als Liste und Auswahl.
- Java-Package `de.hv.burgstrasse.betriebskostenabrechnung`.
- Oberfläche mit PrimeReact Lara Teal.
- Konfiguration in `application.yml`. HTTP-Root ist `/betriebskostenabrechnung`.
- Konsolenausgaben zusätzlich in die aktive Logdatei `logs/betriebskostenabrechnung.log`.
