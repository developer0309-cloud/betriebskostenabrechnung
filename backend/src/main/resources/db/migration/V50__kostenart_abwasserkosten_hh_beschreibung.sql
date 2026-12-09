-- Beschreibung Kostenart Abwasserkosten HH aktualisieren.

UPDATE kostenart
SET beschreibung = 'Schmutzwasser HH/ Gewichte die Gesamtkosten mit dem Quotienten aus der Frischwasserberechnung HH'
WHERE name = 'Abwasserkosten HH'
  AND beschreibung <> 'Schmutzwasser HH/ Gewichte die Gesamtkosten mit dem Quotienten aus der Frischwasserberechnung HH';
