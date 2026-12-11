# Release Notes

Versionierung nach SemVer.

## 0.6.0

- Kostenarten Wasserkosten/Abwasserkosten VH und HH inkl. Beschreibungen; Konstanten WFlVH und WFlHH.
- Abrechnungsprüfung: Umlagen dieser Kostenarten nur Wohnfläche; Seed-Umlagen Vorderhaus.
- Berechnungen Wasserkosten/Abwasserkosten VH (Gesamtbezugsgröße WFlVH) und HH (WFlHH, Korrekturfaktor 1,0), verdrahtet in der Abrechnungserstellung.
- Umlage-Dialog: lange Kostenart-/Schlüssel-Beschreibungen umbrechen.
- Abrechnungs-PDF Deckblatt „Gesamtergebnis“ im A4-Querformat inkl. Tabelle Abrechnung je Mietverhältnis.
- Beleg-Kennzeichen abrechnungsrelevant (Ja/Nein), Bestand und Erfassung standardmäßig Ja; pflegbar in Erfassung und Änderung.
- Optionale Hauszuordnung am Beleg entfernt (Flyway V52); Belege-Übersicht und Pflege ohne Hausfeld.

## 0.5.0

- Kompakte UI-Dichte (`compact.css`): verdichtete Schrift, Abstände und PrimeReact-Komponenten für ~1366px-Laptops; App-Shell nutzt CSS-Variablen.
- Umlagen-Übersicht: API und Dialog über alle Mietverträge, gruppiert nach Mieteinheit, Von und Mieter.
- Abbrechen bei Bearbeitung von Mietverträgen und Belegen; Übersicht-Button linksbündig unter dem Vertragsformular.

## 0.4.0

- Katalog Konstanten (Kürzel, Beschreibung, Wert): LFl, MFl, RWMHH, RWMVH, WFl. Seed aus Bestand (Flyway V15, bereinigt V31, MFl/WFl in V32, RWMHH/RWMVH in V36). Umlagen Grundsteuer/Müllabfuhr/Niederschlagswasser/Strassenreinigung/Versicherungen → Mietfläche (V33); Gebäudereinigung kurzzeitig Mietfläche (V34), wieder Wohneinheit (V35). Read-only-Liste unter Katalog.
- Navigation gruppiert (Einheiten, Bestand, Kosten, Katalog) mit responsiver Sidebar; Menubar-Kontrast bei aktivem Untermenü.

## 0.3.0

- Domänenmodell Häuser: Parkplätze entfallen. Gebäude (Haus) hat Kürzel und Beschreibung. Belege sind optional einem Haus zuordenbar. Bestehende Daten werden per Flyway (V9) migriert. Belege mit Kostenarten auf HH/VH erhalten per V10 automatisch die Hauszuordnung.
- Beleg ohne Valutadatum: obligates Abrechnungsjahr (Flyway V14, Jahr aus bisherigem Valutadatum).
- Katalog Abrechnungsjahre (nur Jahr): Seed 2025 und 2026. CRUD unter Katalog.
- Betriebskostenvorauszahlung am Mieter statt am Mietvertrag (Flyway V12). UI und API unter Bestand → Vorauszahlungen.
- Mietvertrags-Identifikation: `<Gebäudekürzel>-<Mieteinheit-ID>-<fortlaufende Nummer>` (Flyway V11).

## 0.2.0

- CRUD für Belege im Bereich Kosten: Valutadatum, Betrag, optionale Beschreibung, Kostenart und Kennzeichen direkt oder indirekt. Direkte Belege haben fest die Kostenart Direkte Kosten und einen Mieter. Indirekte Belege haben eine der übrigen Kostenarten. Die Identifikation entsteht bei der Anlage.

## 0.1.0

- Erste lauffähige Anwendung: Quarkus-Backend, React-Frontend, JWT-Login, H2, Flyway.
- CRUD für natürliche Personen und Mieter; Mietverträge und Mieteinheiten lesend; Betriebskostenvorauszahlungen am Mietvertrag.
