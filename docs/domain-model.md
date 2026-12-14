# Domänenmodell

Jährliche Verteilung der Betriebskosten eines Einzeleigentümers für seine Mieter. Der Eigentümer arbeitet allein und lokal. Die Verteilung betrifft die Mieteinheiten und wird als PDF ausgegeben.

Konkrete Beteiligungen, natürliche Personen und Beträge sind noch nicht genannt. Sie stehen im Modell als Platzhalter. Die Bezeichnung der Liegenschaft ist Burgstraße 37. Die Liegenschaft ist die Gesamtheit aller Häuser. Die Häuser sind Vorderhaus und Hinterhaus. Das Vorderhaus hat die Mieteinheiten EG, 1. OG, 2. OG, 3. OG und DG. Das Hinterhaus hat die Mieteinheiten Lager, 1. OG, 2. OG und DG.

## Bounded Context

**Name:** Betriebskosten

Ein Kontext. Bestand und die jährliche Verteilung der Betriebskosten gehören zur selben Fachsprache und zum selben jährlichen Vorgang des Eigentümers. Getrennt sind nur die Aggregates, weil Liegenschaft, natürliche Person, Mieter, Mietvertrag, Abrechnungsjahr und Verteilung unterschiedlich lange leben.

| Begriff | Bedeutung in diesem Kontext |
| --- | --- |
| Abrechnungsjahr | Kalenderjahr für die Betriebskostenabrechnung. Der Zeitraum geht vom 1. Januar bis zum 31. Dezember, jeweils einschließlich. Angeboten sind die Jahre 2025 und 2026 |
| Liegenschaft | Wirtschaftliche Einheit des Eigentümers. Die Bezeichnung ist Burgstraße 37. Sie ist die Gesamtheit aller Häuser |
| Gebäude | Haus der Liegenschaft. Hat ein Kürzel und eine Beschreibung. Die Mieteinheiten hängen am Gebäude. Kürzel VH mit Beschreibung Vorderhaus, Kürzel HH mit Beschreibung Hinterhaus |
| Mieteinheit | Einheit an genau einem Haus. Hat eine ID, Wohnfläche und Anzahl Rauchwarnmelder. IDs im Vorderhaus: EG, 1. OG, 2. OG, 3. OG, DG. IDs im Hinterhaus: Lager, 1. OG, 2. OG, DG. Wohnfläche VH: EG 45,75, 1. OG 84,15, 2. OG 84,15, 3. OG 84,15, DG 81,25. Wohnfläche HH: Lager 46,12, 1. OG 44,39, 2. OG 44,39, DG 39,95. Rauchwarnmelder VH: EG 2, 1. OG 3, 2. OG 2, 3. OG 3, DG 3. Rauchwarnmelder HH: Lager 0, 1. OG 3, 2. OG 3, DG 2. Die Anzahl Personen ergibt sich aus dem zum Betrachtungszeitpunkt gültigen Mietvertrag. Die Verteilung der Betriebskosten betrifft sie |
| Natürliche Person | Mensch mit Vorname und Nachname |
| Mieter | Eine oder mehrere natürliche Personen, ohne eigenen Namen |
| Mietvertrag | Regelt die Beziehung genau einer Mieteinheit und genau eines Mieters. Die Identifikation lautet `<Gebäudekürzel>-<Mieteinheit-ID>-<fortlaufende Nummer>`. Hat tagesbasierten Vertragsbeginn und tagesbasiertes Vertragsende. Enthält die Zuordnung von Kostenart zu Kostenschlüssel |
| Betriebskostenvorauszahlung | Geleistete Vorauszahlung eines Mieters. Hat ein Abrechnungsjahr und einen Betrag in EUR und ist genau einem Mieter zugeordnet |
| Verteilung | Verteilung der Betriebskosten genau einer Liegenschaft. Das Ende liegt zwölf Monate nach dem Beginn. Darin liegen Kostenarten und Belege. Eine festgestellte Verteilung bleibt unverändert |
| Kostenart | Umlagefähige Kostengruppe nach der Betriebskostenverordnung (BetrKV). Hat einen Namen und eine Beschreibung. Zu ihr gehört mindestens ein Beleg. Bekannt: Abwasserkosten HH, Abwasserkosten VH, Allgemeinstrom, BetriebsstromHzHH, BetriebsstromHzVH, Gebäudereinigung, Grundsteuer, Müllabfuhr, Niederschlagswasser, Strassenreinigung, Versicherungen, Wartung Rauchwarnmelder HH, Wartung Rauchwarnmelder VH, Wasserkosten HH, Wasserkosten VH |
| Beleg | Nachweis direkter oder indirekter Kosten. Technische Identifikation bei der Anlage, obligates Abrechnungsjahr, obligater Betrag in EUR, optionale Beschreibung, Kostenart (obligat bei indirekt, optional bei direkt), das Kennzeichen direkt oder indirekt und ob er abrechnungsrelevant ist (Standard ja). Ein direkter Beleg hat genau einen Mieter. Ein indirekter Beleg hat eine Kostenart und keinen Mieter |
| Kostenschlüssel | Besteht aus einem eindeutigen Schlüsselwert und einer Beschreibung. Bekannt sind Wohnfläche mit „Umlage nach Wohnfläche in Quadratmeter“, Mietfläche mit „Umlage nach vermieteter Fläche in Quadratmeter“, Wohneinheit mit „Umlage nach Anzahl Wohneinheiten“, Anzahl Rauchwarnmelder mit „Umlage nach Anzahl der installierten Rauchwarnmelder“, direkt mit „Direkte Kostenzuordnung“ und Personen mit „Anzahl Personen“ |
| Konstante | Katalogwert mit Kürzel, Beschreibung und Wert. Bekannt: LFl (Liegenschaftsfläche, 554,30), MFl (Mietfläche = Summe aller Mieteinheiten inkl. Lager, 554,30), RWMHH (Rauchwarnmelder Hinterhaus inklusive Treppenhaus, 10), RWMVH (Rauchwarnmelder Vorderhaus inklusive Treppenhaus, 14), WFl (Wohnfläche = Summe aller Mieteinheiten ohne Lager, 508,18), WFlHH (Wohnfläche Hinterhaus = Summe aller Mieteinheiten HH ohne Lager, 128,73), WFlVH (Wohnfläche Vorderhaus = Summe aller Mieteinheiten VH, 379,45) |

Der Kontext erfasst die umlagefähigen Betriebskosten und ihre Verteilung. Der Volltext des Mietvertrags und der Zahlungsverkehr bleiben außerhalb. Hier zählen Identifikation, Vertragszeit, Betriebskostenvorauszahlungen der Mieter, die Zuordnung von Kostenart zu Kostenschlüssel, Kostenanteile und der Saldo.

## Aggregates

Sieben Aggregates. Änderungen innerhalb eines Aggregates bleiben in sich stimmig. Zwischen Aggregates gelten Verweise auf die Identität.

| Aggregate-Wurzel | Enthaltene Entitäten | Lebensdauer |
| --- | --- | --- |
| Abrechnungsjahr | — | Genau ein Kalenderjahr |
| Liegenschaft | Gebäude, Mieteinheit | Länger als die Mietverträge |
| Natürliche Person | — | Unabhängig von den Verträgen |
| Mieter | — | Über mehrere Mietverträge |
| Mietvertrag | — | Vom Vertragsbeginn bis zum Vertragsende |
| Betriebskostenvorauszahlung | — | Je Abrechnungsjahr und Mieter |
| Verteilung | Kostenart, Beleg | Zwölf Monate, danach unverändert |

### Abrechnungsjahr

Wurzel für das Kalenderjahr der Abrechnung.

**Entitäten**

- **Abrechnungsjahr.** Identität ist das Kalenderjahr. Der Zeitraum geht vom 1. Januar bis zum 31. Dezember dieses Jahres, jeweils einschließlich. Angeboten sind die Jahre 2025 und 2026.

**Wertobjekte**

- **Jahr.** Kalenderjahr, z. B. 2025 oder 2026.
- **Zeitraum.** Vom 1. Januar bis zum 31. Dezember des Jahres, beide Tage eingeschlossen.

**Invarianten**

- Ein Abrechnungsjahr ist genau ein Kalenderjahr.
- Der Zeitraum eines Abrechnungsjahres geht vom 1. Januar bis zum 31. Dezember, jeweils einschließlich.
- Angeboten sind genau die Abrechnungsjahre 2025 und 2026.
- Die Identitäten der Abrechnungsjahre sind disjunkt.

### Liegenschaft

Wurzel des Bestands.

**Entitäten**

- **Liegenschaft.** Identität und Bezeichnung. Die Bezeichnung ist Burgstraße 37. Sie ist die Gesamtheit aller Häuser.
- **Gebäude.** Haus. Gehört zu genau einer Liegenschaft. Hat ein Kürzel und eine Beschreibung. Die beiden Häuser sind Vorderhaus (Kürzel VH) und Hinterhaus (Kürzel HH). Die Mieteinheiten hängen am Gebäude.
- **Mieteinheit.** Gehört zu genau einem Haus. Hat eine ID, Wohnfläche und Anzahl Rauchwarnmelder. Das Vorderhaus hat die Mieteinheiten EG, 1. OG, 2. OG, 3. OG und DG. Das Hinterhaus hat die Mieteinheiten Lager, 1. OG, 2. OG und DG. Die Wohnfläche in Quadratmetern ist im Vorderhaus EG 45,75, 1. OG 84,15, 2. OG 84,15, 3. OG 84,15 und DG 81,25, im Hinterhaus Lager 46,12, 1. OG 44,39, 2. OG 44,39 und DG 39,95. Die Anzahl Rauchwarnmelder ist im Vorderhaus EG 2, 1. OG 3, 2. OG 2, 3. OG 3 und DG 3, im Hinterhaus Lager 0, 1. OG 3, 2. OG 3 und DG 2. Die Anzahl Personen liegt nicht an der Mieteinheit; sie ergibt sich aus dem zum Betrachtungszeitpunkt gültigen Mietvertrag. „Lager“ ist nur die ID einer Mieteinheit im Hinterhaus. Die Verteilung der Betriebskosten betrifft sie.

**Wertobjekte**

- **Bezeichnung.** Bezeichnung der Liegenschaft. Sie lautet Burgstraße 37.
- **Kürzel.** Kurzzeichen eines Hauses. VH steht für Vorderhaus, HH für Hinterhaus.
- **Beschreibung.** Textbeschreibung eines Hauses. Die Beschreibungen sind Vorderhaus und Hinterhaus.
- **ID.** Identität einer Mieteinheit. Innerhalb ihres Hauses eindeutig. Im Vorderhaus: EG, 1. OG, 2. OG, 3. OG, DG. Im Hinterhaus: Lager, 1. OG, 2. OG, DG.
- **Wohnfläche.** Quadratmeter einer Mieteinheit, größer als null. Vorderhaus: EG 45,75, 1. OG 84,15, 2. OG 84,15, 3. OG 84,15, DG 81,25. Hinterhaus: Lager 46,12, 1. OG 44,39, 2. OG 44,39, DG 39,95.
- **Anzahl Rauchwarnmelder.** Ganze Zahl größer oder gleich null, an der Mieteinheit. Vorderhaus: EG 2, 1. OG 3, 2. OG 2, 3. OG 3, DG 3. Hinterhaus: Lager 0, 1. OG 3, 2. OG 3, DG 2.

**Invarianten**

- Die Bezeichnung der Liegenschaft ist Burgstraße 37.
- Die Liegenschaft ist die Gesamtheit aller Häuser. Es gibt genau zwei Häuser.
- Die beiden Häuser haben die Kürzel VH und HH und die Beschreibungen Vorderhaus und Hinterhaus. Die Kürzel sind disjunkt. Die Beschreibungen sind disjunkt.
- Das Vorderhaus hat genau fünf Mieteinheiten mit den IDs EG, 1. OG, 2. OG, 3. OG und DG. Ihre Wohnfläche in Quadratmetern ist EG 45,75, 1. OG 84,15, 2. OG 84,15, 3. OG 84,15 und DG 81,25. Die Anzahl Rauchwarnmelder ist EG 2, 1. OG 3, 2. OG 2, 3. OG 3 und DG 3.
- Das Hinterhaus hat genau vier Mieteinheiten mit den IDs Lager, 1. OG, 2. OG und DG. Ihre Wohnfläche in Quadratmetern ist Lager 46,12, 1. OG 44,39, 2. OG 44,39 und DG 39,95. Die Anzahl Rauchwarnmelder ist Lager 0, 1. OG 3, 2. OG 3 und DG 2.
- Jede Mieteinheit gehört zu genau einem Haus.
- Die ID einer Mieteinheit ist innerhalb ihres Hauses eindeutig.
- Jede Mieteinheit hat eine Wohnfläche größer als null und eine Anzahl Rauchwarnmelder größer oder gleich null.
- Die Verteilung der Betriebskosten betrifft jede Mieteinheit.

### Natürliche Person

Wurzel für den Menschen. Eine natürliche Person hat einen Vornamen und einen Nachnamen.

**Entitäten**

- **Natürliche Person.** Identität, Vorname und Nachname. Vorname und Nachname sind Platzhalter.

**Wertobjekte**

- **Vorname.** Rufname der natürlichen Person.
- **Nachname.** Familienname der natürlichen Person.

**Invarianten**

- Jede natürliche Person hat einen Vornamen und einen Nachnamen.

### Mieter

Wurzel für die Zuordnung der Menschen. Ein Mieter ist eine natürliche Person oder mehrere natürliche Personen und trägt selbst keinen Namen.

**Entitäten**

- **Mieter.** Identität und die zugehörigen natürlichen Personen.

**Invarianten**

- Ein Mieter umfasst mindestens eine natürliche Person. Mehrere natürliche Personen an demselben Mieter sind zulässig.
- Der Mieter trägt keinen Vornamen und keinen Nachnamen.
- Die Identität des Mieters bleibt über mehrere Mietverträge erhalten.

### Mietvertrag

Wurzel für die Beziehung von Mieteinheit und Mieter.

**Entitäten**

- **Mietvertrag.** Regelt die Beziehung genau einer Mieteinheit und genau eines Mieters. Hat eine eindeutige Identifikation, einen tagesbasierten Vertragsbeginn und ein tagesbasiertes Vertragsende. Enthält die Zuordnung von Kostenart zu Kostenschlüssel. Enthält keine Betriebskostenvorauszahlung.

**Wertobjekte**

- **Identifikation.** Kennung des Mietvertrags, eindeutig unter allen Mietverträgen. Sie hat die Form `<Gebäudekürzel>-<Mieteinheit-ID>-<fortlaufende Nummer>`. Gebäudekürzel ist VH oder HH. Mieteinheit-ID ist die ID der gewählten Mieteinheit. Die fortlaufende Nummer ist eine positive ganze Zahl und läuft über alle Mietverträge.
- **Tag.** Ein Kalendertag. Vertragsbeginn und Vertragsende sind Tage.
- **Vertragszeit.** Die Tage vom Vertragsbeginn bis zum Vertragsende, beide Tage eingeschlossen.
- **Zuordnung.** Verbindet in diesem Mietvertrag genau eine Kostenart mit genau einem Kostenschlüssel. Am Mietvertrag anlegbar und löschbar. Die konkreten Paare sind Platzhalter.

**Invarianten**

- Ein Mietvertrag hat genau eine eindeutige Identifikation, genau eine Mieteinheit und genau einen Mieter. Die Identifikation folgt `<Gebäudekürzel>-<Mieteinheit-ID>-<fortlaufende Nummer>`.
- Vertragsbeginn und Vertragsende sind Kalendertage. Der Vertragsbeginn liegt nicht nach dem Vertragsende.
- Alle natürlichen Personen dieses Mieters sind für die gesamte Vertragszeit zugeordnet.
- Die Anzahl Personen einer Mieteinheit zum Betrachtungszeitpunkt ist die Anzahl der natürlichen Personen des Mieters am dann gültigen Mietvertrag. Ohne gültigen Mietvertrag ist die Anzahl null.
- Eine Mieteinheit kann mehrere Mietverträge haben. Deren Vertragszeiten sind getrennt und haben keinen gemeinsamen Tag.
- Der Mietvertrag enthält die Zuordnung von Kostenart zu Kostenschlüssel. Jede Kostenart kommt darin höchstens einmal vor. Eine Zuordnung wird am Mietvertrag angelegt oder gelöscht.

### Betriebskostenvorauszahlung

Wurzel für die geleistete Vorauszahlung eines Mieters.

**Entitäten**

- **Betriebskostenvorauszahlung.** Identität, Verweis auf genau ein Abrechnungsjahr, Betrag in EUR und Verweis auf genau einen Mieter.

**Wertobjekte**

- **Geldbetrag.** Euro, auf den Cent genau, größer oder gleich null.

**Invarianten**

- Eine Betriebskostenvorauszahlung hat genau ein Abrechnungsjahr, genau einen Betrag und genau einen Mieter.
- Je Mieter und Abrechnungsjahr gibt es höchstens eine Betriebskostenvorauszahlung.
- Der Betrag ist größer oder gleich null.

### Verteilung

Wurzel des Vorgangs einer Liegenschaft. Eine festgestellte Verteilung bleibt unverändert. Eine Korrektur ist eine neue Fassung.

**Entitäten**

- **Verteilung.** Verweist auf genau eine Liegenschaft. Das Ende liegt zwölf Monate nach dem Beginn. Status ist `Entwurf` oder `festgestellt`. Hat eine Fassung.
- **Kostenart.** Kostengruppe mit Name und Beschreibung, mit mindestens einem Beleg. Welcher Kostenschlüssel sie verteilt, steht in der Zuordnung des Mietvertrags. Bekannt sind Abwasserkosten HH, Abwasserkosten VH, Allgemeinstrom, BetriebsstromHzHH, BetriebsstromHzVH, Gebäudereinigung, Grundsteuer, Müllabfuhr, Niederschlagswasser, Strassenreinigung, Versicherungen, Wartung Rauchwarnmelder HH, Wartung Rauchwarnmelder VH, Wasserkosten HH und Wasserkosten VH.
- **Beleg.** Nachweis direkter oder indirekter Kosten. Die technische Identifikation entsteht bei der Anlage und bleibt. Abrechnungsjahr und Betrag in EUR sind obligat; der Betrag ist auf den Cent genau, bei indirekten Belegen größer oder gleich null, bei direkten auch negativ. Die Beschreibung ist optional. Das Kennzeichen ist direkt oder indirekt. Ob der Beleg abrechnungsrelevant ist, ist obligat (Standard ja). Die Kostenart ist bei indirekten Belegen obligat, bei direkten optional. Ein direkter Beleg hat genau einen Mieter. Ein indirekter Beleg hat keinen Mieter. Aussteller und Leistungszeitraum sind Platzhalter.

**Wertobjekte**

- **Beteiligungszeitraum.** Schnittmenge aus der Vertragszeit des Mietvertrags und der Verteilung.
- **Kostenschlüssel.** Besteht aus einem Schlüsselwert und einer Beschreibung.
- **Schlüsselwert.** Kennung eines Kostenschlüssels, eindeutig unter allen Kostenschlüsseln. Bekannt sind Wohnfläche, Mietfläche, Wohneinheit, Anzahl Rauchwarnmelder, direkt und Personen.
- **Beschreibung.** Text zum Schlüsselwert. Zur Wohnfläche lautet sie „Umlage nach Wohnfläche in Quadratmeter“, zu Mietfläche „Umlage nach vermieteter Fläche in Quadratmeter“, zu Wohneinheit „Umlage nach Anzahl Wohneinheiten“, zu Anzahl Rauchwarnmelder „Umlage nach Anzahl der installierten Rauchwarnmelder“, zu direkt „Direkte Kostenzuordnung“ und zu Personen „Anzahl Personen“.
- **Kostenanteil.** Geldbetrag des Mietvertrags an einer Kostenart.
- **Saldo.** Kostenanteil minus angerechnete Betriebskostenvorauszahlungen des Mieters. Positiv ist eine Nachzahlung des Mieters, negativ ein Guthaben des Mieters. Gilt für den einen Mieter des Mietvertrags, gemeinsam für seine natürlichen Personen.
- **Eigentümeranteil.** Anteil aus Leerstand und aus nicht umlagefähigen Belegteilen. Er bleibt beim Eigentümer.

**Invarianten**

- Das Ende der Verteilung liegt zwölf Monate nach dem Beginn. Verteilungen derselben Liegenschaft überlappen sich nicht.
- Jeder Kostenschlüssel hat genau einen Schlüsselwert und genau eine Beschreibung. Die Schlüsselwerte sind disjunkt.
- Es gibt den Kostenschlüssel mit dem Schlüsselwert Wohnfläche und der Beschreibung „Umlage nach Wohnfläche in Quadratmeter“.
- Es gibt den Kostenschlüssel mit dem Schlüsselwert Mietfläche und der Beschreibung „Umlage nach vermieteter Fläche in Quadratmeter“.
- Es gibt den Kostenschlüssel mit dem Schlüsselwert Wohneinheit und der Beschreibung „Umlage nach Anzahl Wohneinheiten“.
- Es gibt den Kostenschlüssel mit dem Schlüsselwert Anzahl Rauchwarnmelder und der Beschreibung „Umlage nach Anzahl der installierten Rauchwarnmelder“.
- Es gibt den Kostenschlüssel mit dem Schlüsselwert direkt und der Beschreibung „Direkte Kostenzuordnung“.
- Es gibt den Kostenschlüssel mit dem Schlüsselwert Personen und der Beschreibung „Anzahl Personen“.
- Zu jeder Kostenart gehört mindestens ein Beleg.
- Ein Beleg gehört zu genau einer Kostenart. Er hat genau eine technische Identifikation, genau ein Abrechnungsjahr und genau einen Betrag in EUR. Die Identifikation entsteht bei der Anlage und ändert sich nicht. Wirksam ist der Teil seines Leistungszeitraums, der in der Verteilung liegt.
- Ein Beleg ist entweder direkt oder indirekt. Ein direkter Beleg verweist auf genau einen Mieter; die Kostenart ist optional; der Betrag darf negativ sein. Ein indirekter Beleg hat eine Kostenart und keinen Mieter; der Betrag ist größer oder gleich null.
- Ein Beleg ist abrechnungsrelevant oder nicht. Neu angelegte und bestehende Belege sind standardmäßig abrechnungsrelevant.
- Für jeden Mietvertrag, dessen Vertragszeit die Verteilung schneidet, gibt es genau einen Beteiligungszeitraum, Kostenanteile und genau einen Saldo.
- Saldo gleich Kostenanteil minus angerechnete Betriebskostenvorauszahlungen des Mieters am Mietvertrag.
- Je Kostenart gilt: Summe der Kostenanteile plus Eigentümeranteil aus Leerstand gleich dem umlagefähigen Betrag.
- Restcents bei der Verteilung werden nach unten abgerundet.
- Nach der Feststellung gehen Kostenanteile, angerechnete Betriebskostenvorauszahlungen und der Saldo eines Mietvertrags als PDF dem Mieter innerhalb von zwölf Monaten nach Ende der Verteilung zu.

## Kostenarten

Eine Kostenart hat einen Namen und eine Beschreibung.

Bekannte Kostenarten:

- Abwasserkosten HH — Schmutzwasser HH/ Gewichte die Gesamtkosten mit dem Quotienten aus der Frischwasserberechnung HH
- Abwasserkosten VH — Schmutzwasser VH/ Gewichte die Gesamtkosten mit dem Quotienten aus der Frischwasserberechnung VH
- Allgemeinstrom — Allgemeinstrom abzgl. Betriebsstromkosten Heizung VH und abzgl. Betriebsstromkosten Heizung HH
- BetriebsstromHzHH — Betriebsstrom Heizung HH. Ergibt sich aus 3% der Brennstoffkosten für das Hinterhaus
- BetriebsstromHzVH — Betriebsstrom Heizung VH. Ergibt sich aus 3% der Brennstoffkosten für das Vorderhaus
- Gebäudereinigung — Gebäudereinigung
- Grundsteuer — Grundsteuer
- Müllabfuhr — Müllabfuhr/ Müllbeseitigung
- Niederschlagswasser — Niederschlagswasser
- Strassenreinigung — Strassenreinigung
- Versicherungen — Gebäudeversicherung/ Glasversicherung
- Wartung Rauchwarnmelder HH — Wartung Rauchwarnmelder Hinterhaus
- Wartung Rauchwarnmelder VH — Wartung Rauchwarnmelder Vorderhaus
- Wasserkosten HH — Frischwasser HH/ Verbrauchsmenge ergibt sich aus der Summe einzelner Verbräuche (Verbrauch Warm- und Kaltwasser) im Hinterhaus. Bilde den Quotient aus Verbrauchsmenge und Gesamtmenge und multipliziere mit den Gesamtkosten
- Wasserkosten VH — Frischwasser VH/ Verbrauchsmenge ergibt sich aus dem Gesamtverbrauch abzgl. der Summe einzelner Verbräuche (Verbrauch Warm- und Kaltwasser) im Hinterhaus. Bilde den Quotient aus Verbrauchsmenge und Gesamtmenge und multipliziere mit den Gesamtkosten

Die Kostenart für direkte Belege und weitere Kostenarten werden bei Bedarf ergänzt.

Welchen Kostenschlüssel der Mietvertrag einer Kostenart zuordnet, pflegt der Eigentümer am Mietvertrag. Für Allgemeinstrom sind nur Wohnfläche und Personen erlaubt; für Niederschlagswasser, Müllabfuhr, Strassenreinigung, Grundsteuer und Versicherungen nur Mietfläche; für Gebäudereinigung nur Wohneinheit oder Wohnfläche; für Wartung Rauchwarnmelder HH und Wartung Rauchwarnmelder VH nur Anzahl Rauchwarnmelder oder Wohnfläche; für Wasserkosten HH, Abwasserkosten HH, Wasserkosten VH und Abwasserkosten VH nur Wohnfläche. Seed: alle Mietverträge haben die Umlagen Müllabfuhr → Mietfläche, Strassenreinigung → Mietfläche, Grundsteuer → Mietfläche, Versicherungen → Mietfläche und Gebäudereinigung → Wohneinheit; Mietverträge der Mieteinheiten im Vorderhaus zusätzlich Wasserkosten VH → Wohnfläche und Abwasserkosten VH → Wohnfläche. Weitere konkrete Paare sind noch nicht festgelegt. Umlagen nach Wohnfläche verwenden als Gesamtbezugsgröße die Konstante WFl (Summe Mieteinheiten ohne Lager), Umlagen nach Mietfläche die Konstante MFl (Summe aller Mieteinheiten inkl. Lager), jeweils zeitgewichtet. Gebäudereinigung nach Wohneinheit: jeder betroffene Vertrag zählt als 1; Gesamtbezugsgröße ist die Summe der nach Nutzungsdauer gewichteten Verträge. Wartung Rauchwarnmelder HH nach Anzahl Rauchwarnmelder: individuelle Bezugsgröße = Anzahl Rauchwarnmelder der Mieteinheit, Gesamtbezugsgröße = Konstante RWMHH, zeitgewichtet; alternativ nach Wohnfläche mit Gesamtbezugsgröße WFl. Wartung Rauchwarnmelder VH ebenso (Anzahl → RWMVH, Wohnfläche → WFl). Wasserkosten HH und Abwasserkosten HH nach Wohnfläche: individuelle Bezugsgröße = Wohnfläche der Mieteinheit, Gesamtbezugsgröße = Konstante WFlHH (Wohnfläche Hinterhaus), zeitgewichtet. Wasserkosten VH und Abwasserkosten VH nach Wohnfläche: individuelle Bezugsgröße = Wohnfläche der Mieteinheit, Gesamtbezugsgröße = Konstante WFlVH (Wohnfläche Vorderhaus), zeitgewichtet.

## Kosten

Ein Beleg erfasst direkte oder indirekte Kosten, bevor sie einer Verteilung zugeordnet werden. Die Identifikation ist technisch und entsteht bei der Anlage. Abrechnungsjahr und Betrag in EUR sind obligat; der Betrag ist auf den Cent genau. Bei indirekten Belegen ist er größer oder gleich null, bei direkten auch negativ erlaubt. Die Beschreibung ist optional. Das Kennzeichen ist direkt oder indirekt und obligat. Ob der Beleg abrechnungsrelevant ist, ist obligat und bei der Erfassung mit ja vorbelegt.

Ein direkter Beleg hat genau einen Mieter; die Kostenart ist optional. Ein indirekter Beleg hat eine Kostenart und keinen Mieter.

## Platzhalter

Noch nicht genannt und deshalb ohne konkreten Inhalt:

- Vorname und Nachname der natürlichen Personen
- Vertragsbeginn und Vertragsende der Mietverträge
- Konkrete Paare Kostenart → Kostenschlüssel je Mietvertrag
- Konkrete Beginn- und Enddaten der Verteilungen
- Aussteller und Leistungszeitraum der Belege
- Konkrete Jahre und Beträge der Betriebskostenvorauszahlungen

## Abrechnungsdaten (transient)

Beim Erstellen der Abrechnung werden die berechneten Umlagen transient gesammelt (nicht persistiert, JSON-serialisierbar). Root: Abrechnungsjahr, Zeitraum, Jahresdauer; Summen `umlagenNachKostenart` (Belegbeträge) und `umgelegtNachKostenart` (finale Anteile); Liste `vertraege` mit Mietvertrag-ID, optionalen Labels (Mieter, Mieteinheit), Von/Bis, Wohnfläche, Sortierschlüsseln (Gebäude-/Mieteinheit-ID) und `vorauszahlung` (Betriebskostenvorauszahlung des Mieters für das Abrechnungsjahr, sonst leer), sortiert wie Bestand → Verträge. Je Vertrag und umgelegter Kostenart: Umlageschlüssel, individuelle Bezugsgröße, Abrechnungsdauer, Gesamtbezugsgröße, Abrechnungsjahrdauer, Belegbetrag, vorläufiger Kostenanteil, vorläufige Gesamtsumme, Korrekturfaktor und finaler Kostenanteil. Abrechnungsrelevante direkte Belege des Jahres fließen als Kostenart „Direkte Kosten“ (Umlageschlüssel `direkt`) ein: Summe je Mieter, Zuordnung zum ersten aktiven Mietvertrag des Mieters; sie erhöhen Betriebskosten/Umgelegt und den Kostenanteil des Vertrags. Das Abrechnungs-PDF beginnt mit dem Deckblatt „01 Gesamtergebnis“ (A4-Querformat): Titel, Betriebskostenabrechnung mit Jahr und Zeitraum, Adresse der Liegenschaft, Kacheln Betriebskosten (Summe Umlagen inkl. direkte Kosten), Vorauszahlungen, Umgelegt und Differenz Vorauszahlungen − Umgelegt als Nachzahlung (Differenz < 0) bzw. Gutschrift, darunter Tabelle „Abrechnung je Mietverhältnis“ (Kostenanteil = Summe finaler Kostenanteile inkl. direkter Kosten, Saldo = Kostenanteil − Vorauszahlung, Ergebnis Nachzahlung bei Saldo > 0, Gutschrift bei Saldo < 0, leer bei Saldo = 0; Summenzeile für Kostenanteil, Vorauszahlung und Saldo). Seite 2 ist „02 Kostenverteilung“ (A4-Querformat): Tabelle Kostenart, Gesamt (Belegsumme), Umgelegt (Summe finaler Kostenanteile über die MV-Spalten) und Saldo (Gesamt − Umgelegt; Sonderfall Wasserkosten HH und Abwasserkosten HH: Kostenarten-Rest nach Umlage = 0, fachlich über Direkte Kosten, Belegsumme = umgelegter Betrag), über die Kostenarten der relevanten Mietverträge case-insensitive alphabetisch; danach eine Spalte je relevantem Mietvertrag (Überschrift `Einheiten-ID Mieterkürzel`, Einheiten-ID = fachliche Bezeichnung wie UI-Spalte „ID“, z. B. `1. OG ABE`; Zellen = finaler Kostenanteil). Mieterkürzel: je Person erster Buchstabe Vorname + erster und letzter Buchstabe Nachname (UPPERCASE), mehrere Personen komma-separiert. Seite 3 ist „03 Prüfungen“ (A4-Querformat; Kopf/Fuß analog zu 01/02, Kacheln Betriebskosten = Summe der abrechnungsrelevanten Belege/`umlagenNachKostenart`, Vorauszahlungen = Summe der Vorauszahlungen der relevanten Mietverträge, Nachzahlungen/Gutschriften/Offene Betriebskosten und darunter Rechnerische Abstimmung (01 Kostenverteilung, 02 Abrechnungssaldo, 03 Kontrollrechnung) analog Vorlage; Wasserkosten/Abwasserkosten-HH-Belegsumme = umgelegter Betrag, Rest fachlich über Direkte Kosten).

## Prüfung vor Abrechnungserstellung

Vor der Erstellung der Abrechnung prüft die Anwendung die Datengrundlage für ein Abrechnungsjahr. Das Ergebnis listet Prüfpunkte mit bestanden/nicht bestanden und den Gesamtstatus „Abrechnung kann erstellt werden: ja/nein“. Abrechnung ist nur möglich, wenn alle Punkte bestanden sind. Zusätzlich listet das Ergebnis alle Mietverträge, die das Kalenderjahr schneiden oder berühren (Mieter, Mieteinheit, von, bis).

Geprüfte Punkte:

- Abrechnungsjahr existiert im Katalog
- Für jede Mieteinheit sind die Mietverträge in diesem Kalenderjahr lückenlos (keine Lücke zwischen den auf das Jahr geschnittenen Vertragszeiträumen)
- Jeder Mieter der Mietverträge, die das Jahr betreffen, hat mindestens eine natürliche Person
- Belege für das Jahr sind vorhanden; indirekte Belege haben eine Kostenart
- Keine überlappenden Mietverträge derselben Mieteinheit im Jahr
- Häuser und Einheiten der betroffenen Verträge sind vollständig (Wohnfläche, Rauchwarnmelder)
- Keine offenen oder ungültigen Belege (Betrag und Jahrzuordnung; Valuta ist im Modell durch die Jahrzuordnung ersetzt)
- Aktive Mietverträge mit Umlage Allgemeinstrom verwenden dafür nur Wohnfläche oder Personen
- Aktive Mietverträge mit Umlage Niederschlagswasser verwenden dafür nur Mietfläche
- Aktive Mietverträge mit Umlage Müllabfuhr verwenden dafür nur Mietfläche
- Aktive Mietverträge mit Umlage Strassenreinigung verwenden dafür nur Mietfläche
- Aktive Mietverträge mit Umlage Grundsteuer verwenden dafür nur Mietfläche
- Aktive Mietverträge mit Umlage Versicherungen verwenden dafür nur Mietfläche
- Aktive Mietverträge mit Umlage Gebäudereinigung verwenden dafür nur Wohneinheit oder Wohnfläche
- Aktive Mietverträge mit Umlage Wartung Rauchwarnmelder HH verwenden dafür nur Anzahl Rauchwarnmelder oder Wohnfläche
- Aktive Mietverträge mit Umlage Wartung Rauchwarnmelder VH verwenden dafür nur Anzahl Rauchwarnmelder oder Wohnfläche
- Aktive Mietverträge mit Umlage Wasserkosten HH verwenden dafür nur Wohnfläche
- Aktive Mietverträge mit Umlage Abwasserkosten HH verwenden dafür nur Wohnfläche
- Aktive Mietverträge mit Umlage Wasserkosten VH verwenden dafür nur Wohnfläche
- Aktive Mietverträge mit Umlage Abwasserkosten VH verwenden dafür nur Wohnfläche

## Offen

- Welche Kostenart ein Mietvertrag welchem Kostenschlüssel zuordnet (außer Allgemeinstrom: nur Wohnfläche oder Personen; Niederschlagswasser, Müllabfuhr, Strassenreinigung, Grundsteuer und Versicherungen: nur Mietfläche; Gebäudereinigung: nur Wohneinheit oder Wohnfläche; Wartung Rauchwarnmelder HH/VH: nur Anzahl Rauchwarnmelder oder Wohnfläche; Wasserkosten HH/VH und Abwasserkosten HH/VH: nur Wohnfläche)
- Erfassung des Verbrauchs
- Konkrete Umlageklauseln der Mietverträge
