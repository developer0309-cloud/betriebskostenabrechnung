# Technische Rahmenbedingungen

Jährliche Betriebskostenabrechnung für die eigenen Mieter. Die Fachsprache steht in `docs/domain-model.md`. Dieses Dokument hält den technischen Rahmen fest.

## Zweck

- Ein Nutzer: der Eigentümer.
- Sprache der Anwendung: Deutsch.
- Bedienung über die Weboberfläche.
- Die Abrechnung wird als PDF ausgegeben.
- Lokal ist die Oberfläche mit Anmeldung erreichbar. Benutzername und Passwort stehen in der Quarkus-Applikationsdatei. Die Sitzung läuft über JWT.
- Erste Version: 0.1.0.
- Der Betrieb ist zuerst lokal. Ein späterer Betrieb im Web ist Perspektive, siehe Deployment.

## Architektur

- Fachliche Struktur nach Domain-driven Design.
- Zwei Module: `frontend/` und `backend/`.
- Ein Prozess: das Java-Backend liefert die gebaute Oberfläche aus.
- Das Frontend spricht das Backend über REST an.
- Beträge sind `BigDecimal`.
- Datum und Zeit liegen in `Europe/Berlin`.
- Versionierung nach SemVer. Die erste gefasste Version ist 0.1.0.

## Stack

| Bereich | Festlegung |
| --- | --- |
| Backend | Quarkus, Java 25 |
| Build Backend | Maven 3.9, Wrapper `mvnw` |
| Oberfläche | React, TypeScript, PrimeReact Community |
| Frontend-Build | Vite, npm, Node 24 |
| API | REST, beschrieben mit OpenAPI |
| Persistenz | Lokal H2 als Datei. Hibernate unter Blaze Persistence, Schema mit Flyway in Standard-SQL |
| PDF | Apache PDFBox 3.0.8 |
| Tests | JUnit 5 im Backend. Keine Frontend-Tests |

PrimeReact Community ist bei gegebener Eligibility kostenfrei. Eine Einzelperson ist zulässig. Die Version bleibt offen, ohne Festlegung auf 10 oder 11. MIT-Releases (v10) bleiben MIT. Ab v11 ist eine Community-Lizenz mit Registrierung möglich. Das Theme ist Lara Teal. In PrimeReact 10 ist das die Datei `primereact/resources/themes/lara-light-teal/theme.css`.

## Build und Start

Lokaler Start aus dem Backend-Modul:

```text
./mvnw quarkus:dev
```

Der Dev-Server hört auf Port **29215** unter dem HTTP-Root `/betriebskostenabrechnung`. Ein Befehl startet Backend und Oberfläche zusammen. Quarkus Quinoa baut und liefert die Vite-Oberfläche; im Dev-Modus startet Quinoa den Vite-Dev-Server (Port 5173) und proxied die UI. Frontend-Änderungen erscheinen nach Speichern ohne erneutes `npm run build` und ohne separates `npm run dev`. Die Oberfläche ist unter `http://localhost:29215/betriebskostenabrechnung/` erreichbar.

Dieselben Konsolenausgaben schreibt Quarkus zusätzlich in eine Datei im Arbeitsverzeichnis des Backends. Die aktive Logdatei heißt `logs/betriebskostenabrechnung.log` und endet auf `.log`. Ein Neustart rotiert sie nicht. Erst wenn die Datei 10 MB erreicht, bleibt `betriebskostenabrechnung.log` die aktive Datei und das Archiv heißt `betriebskostenabrechnung.log.1`.

## API

- Schnittstelle zwischen Oberfläche und Backend: REST.
- Der Vertrag der Schnittstelle liegt als OpenAPI vor.
- Die Oberfläche ist der einzige Zugang. Es gibt keine zweite Bedienung neben der Weboberfläche.

## Anmeldung

Lokal mit Anmeldung. Benutzername und Passwort werden in der Quarkus-Applikationsdatei `application.yml` gepflegt. Nach erfolgreicher Anmeldung erhält der Eigentümer ein JWT.

## Bestand in 0.1.0

- Der Start legt den Bestand aus dem Domänenmodell als Seed an: Liegenschaft Burgstraße 37, Vorderhaus und Hinterhaus, deren Mieteinheiten mit Wohnfläche und Anzahl Rauchwarnmelder, Parkplätze 1 bis 4.
- Gebäudekürzel: VH für Vorderhaus, HH für Hinterhaus.
- Die Identifikation eines Mietvertrags hat die Form `<Gebäudekürzel>-<Mieteinheit-ID>-<fortlaufende Nummer>`. Die Nummer ist positiv und läuft über alle Mietverträge.
- Abrechnungsjahre sind der Katalog 2025 und 2026 (`/api/abrechnungsjahre`, nur Lesen). Zeitraum je Jahr: 1.1.–31.12.
- Konstanten sind Katalogwerte mit Kürzel, Beschreibung und Wert (`/api/konstanten`, nur Lesen). Bekannt: LFl Liegenschaftsfläche (554,30), MFl Mietfläche (Summe aller Mieteinheiten inkl. Lager, 554,30), RWMHH Rauchwarnmelder Hinterhaus inklusive Treppenhaus (10), RWMVH Rauchwarnmelder Vorderhaus inklusive Treppenhaus (14), WFl Wohnfläche (Summe aller Mieteinheiten ohne Lager, 508,18), WFlHH Wohnfläche Hinterhaus (Summe aller Mieteinheiten HH ohne Lager, 128,73), WFlVH Wohnfläche Vorderhaus (Summe aller Mieteinheiten VH, 379,45).
- Betriebskostenvorauszahlungen gehören zum Mieter (`/api/betriebskostenvorauszahlungen`), nicht zum Mietvertrag. Je Mieter und Abrechnungsjahr höchstens ein Betrag.
- Mieteinheiten werden nur gewählt. Sie werden nicht neu angelegt, geändert oder gelöscht.
- Die Zuordnung von Kostenart zu Kostenschlüssel am Mietvertrag folgt später und ist nicht Teil von 0.1.0.
- Kostenarten sind Katalogwerte mit Name und Beschreibung (`/api/kostenarten`, nur Lesen). Seed: Abwasserkosten HH, Abwasserkosten VH, Allgemeinstrom, BetriebsstromHzHH, BetriebsstromHzVH, Gebäudereinigung, Grundsteuer, Müllabfuhr, Niederschlagswasser, Strassenreinigung, Versicherungen, Wartung Rauchwarnmelder HH, Wartung Rauchwarnmelder VH, Wasserkosten HH, Wasserkosten VH.
- Kosten sind Belege unter `/api/belege`. Ein Beleg hat eine technische Identifikation, Abrechnungsjahr, Betrag in EUR (indirekt ≥ 0, direkt auch negativ), eine optionale Beschreibung, eine Kostenart (FK auf den Katalog; obligat bei indirekt, optional bei direkt), das Kennzeichen direkt oder indirekt und ob er abrechnungsrelevant ist (Standard ja; Anzeige Ja/Nein). Die Oberfläche nennt den Bereich Kosten.

- Abrechnung erstellen (`POST /api/abrechnung/{jahr}/erstellen`) liefert neben Status, Protokoll und PDF transient `abrechnungsdaten` (Abrechnungsjahr, Zeitraum, Jahresdauer, Summen je Kostenart inkl. abrechnungsrelevanter direkter Kosten, Verträge mit Vorauszahlung des Mieters für das Jahr und vollständigen Umlage-Zwischenwerten), JSON-serialisierbar, nicht persistiert. Das PDF beginnt mit dem Deckblatt „01 Gesamtergebnis“ (Betriebskosten, Vorauszahlungen, Umgelegt, Nachzahlung/Gutschrift; direkte Kosten sind in den Summen und Kostenanteilen enthalten), enthält als Seite 2 „02 Kostenverteilung“ (A4-Querformat; Kostenarten alphabetisch mit Gesamt = Belegsumme, Umgelegt = Summe finaler Kostenanteile je Zeile, Saldo = Gesamt − Umgelegt, Sonderfall Wasserkosten HH und Abwasserkosten HH: Kostenarten-Rest nach Umlage = 0 (Belegsumme in den Abrechnungsdaten auf umgelegten Betrag gesetzt; fachlich Rest über Direkte Kosten), sowie Spalten je Mietvertrag: fachliche Einheiten-ID (= `bezeichnung` wie UI-Spalte „ID“) + Mieterkürzel) und als Seite 3 „03 Prüfungen“ (A4-Querformat; Kopf/Fuß analog, Kacheln Betriebskosten, Vorauszahlungen, Nachzahlungen/Gutschriften/Offene Betriebskosten sowie Rechnerische Abstimmung analog Vorlage: 01 Kostenverteilung, 02 Abrechnungssaldo, 03 Kontrollrechnung; Wasserkosten/Abwasserkosten-HH-Belegsumme = umgelegter Betrag, Rest fachlich über Direkte Kosten); danach je relevante Mietvertrag eine Seite „Einzelabrechnung“ (Sortierung wie Bestand → Verträge; Kopf: Wohneinheit, Mieter, Nutzungszeitraum = Schnitt Abrechnungsjahr ∩ Mietvertragsgültigkeit inkl. Tageszahl; Tabelle der umgelegten Kostenarten: Kostenarten, Betrag, Schlüssel, Bezugsgröße, Gesamtbezugsgröße, Kostenteil (unkorrigiert), Korrekturfaktor, Kostenanteil sowie Summenzeile über die finalen Kostenanteile; darunter drei Kacheln: Vorauszahlungen, Kostenanteil, Differenz Vorauszahlungen−Kostenanteil mit Label Nachzahlung wenn &lt; 0 sonst Gutschrift); anschließend die Mieter-Erläuterung aus `docs/kostenanteil-berechnung-mieter.md` (Classpath-Kopie unter `backend/src/main/resources/docs/`); Fußzeile aller Seiten mit App-Version und Erstellungsdatum (tt.MM.yyyy).

## Persistenz

- Lokal liegen die Daten in einer H2-Datei. Es läuft kein eigener Datenbankserver.
- Hibernate arbeitet unter Blaze Persistence.
- Das Schema entsteht mit Flyway. Die lokale Datei ist `C:\Users\ctwei\OneDrive\Dokumente\Burgstrasse\Betriebskostenabrechnung\betriebskosten.mv.db`. Liegt sie hinter den Migrationen zurück, nur diese H2-Datei löschen und neu starten. Flyway legt den Bestand dann neu an. Die übrigen Dateien in dem Ordner bleiben.
- Die Migrationen sind Standard-SQL. Damit bleibt ein späterer Wechsel der Datenbank vorbereitet.
- Für den späteren Web-Betrieb ist H2 technisch möglich, aber ungeeignet: Dateisperren, Backup, mehrere Instanzen und das Hosting sprechen dagegen. Eher kommt dann PostgreSQL oder MySQL. Eine Server-Datenbank wird jetzt nicht festgelegt.

## Deployment

Heute läuft die Anwendung lokal.

Perspektive ist ein Betrieb im Web auf einem Webserver mit Java-Hosting, zum Beispiel bei Strato. Auslieferung als Fat-JAR. Dieselbe Anwendung liefert Oberfläche und Backend aus. Die Datenbank dafür ist eher PostgreSQL oder MySQL; H2 bleibt die lokale Datei. Benutzername und Passwort stehen in der Quarkus-Applikationsdatei. Die konkreten Hosting-Parameter und die Server-Datenbank sind für diesen späteren Schritt noch nicht festgelegt.

## Offen

- Konkrete Hosting-Parameter des Fat-JAR.
- Server-Datenbank für den Web-Betrieb, PostgreSQL oder MySQL, noch ohne Festlegung.
- Version von PrimeReact Community, ohne Festlegung auf 10 oder 11.
- Gepinnte Versionen von Quarkus, Blaze Persistence, Flyway, H2, PDFBox und Vite. Fest stehen Java 25, Maven 3.9 und Node 24.
