-- Beschreibung Kostenart Abwasserkosten VH aktualisieren.

UPDATE kostenart
SET beschreibung = 'Schmutzwasser VH/ Gewichte die Gesamtkosten mit dem Quotienten aus der Frischwasserberechnung VH'
WHERE name = 'Abwasserkosten VH'
  AND beschreibung <> 'Schmutzwasser VH/ Gewichte die Gesamtkosten mit dem Quotienten aus der Frischwasserberechnung VH';
